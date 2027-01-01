
package com.hdev.Drive_Service.service;

import com.hdev.Drive_Service.client.StorageClient;
import com.hdev.Drive_Service.dto.FileDownload;
import com.hdev.Drive_Service.dto.StorageUsageResponse;
import com.hdev.Drive_Service.model.DriveItem;
import feign.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;


import java.util.List;
import java.util.UUID;

@Service
public class DriveService {

    private static final Logger log =
            LoggerFactory.getLogger(DriveService.class);

    private final ItemService itemService;
    private final StorageClient storageClient;
    private final FileValidationService fileValidationService;

    public DriveService(
            ItemService itemService,
            StorageClient client,
            FileValidationService fileValidationService
    ) {
        this.itemService = itemService;
        this.storageClient = client;
        this.fileValidationService = fileValidationService;
    }

    public DriveItem createFolder(String name, UUID parentId, UUID ownerId) {
        return itemService.create(
                name, ownerId, parentId, DriveItem.Kind.FOLDER, 0, null
        );
    }

    public List<DriveItem> list(UUID parentId, UUID ownerId) {
        return itemService.list(parentId, ownerId);
    }

    public DriveItem getItem(UUID id, UUID ownerId) {
        return itemService.get(id, ownerId);
    }

    public DriveItem upload(MultipartFile file, UUID parentId, UUID ownerId) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select a file to upload"
            );
        }

        String verifiedMediaType =
                fileValidationService.validateAndDetect(file);

        String safeFilename =
                fileValidationService.sanitizeFilename(
                        file.getOriginalFilename()
                );

        DriveItem item = itemService.create(
                safeFilename,
                ownerId,
                parentId,
                DriveItem.Kind.FILE,
                file.getSize(),
                verifiedMediaType
        );

        try {
            storageClient.put(item.getId(), file);
            return itemService.ready(item.getId(), ownerId);

        } catch (RuntimeException e) {
            try {
                storageClient.delete(item.getId());
                itemService.remove(item.getId(), ownerId);
            } catch (RuntimeException cleanupFailure) {
                log.warn(
                        "Pending upload {} needs cleanup",
                        item.getId(),
                        cleanupFailure
                );
            }

            throw e;
        }
    }

    public FileDownload download(UUID id, UUID ownerId) {
        DriveItem item = itemService.get(id, ownerId);

        if (item.getKind() != DriveItem.Kind.FILE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A folder has no content"
            );
        }

        Response response = storageClient.get(id);

        return new FileDownload(
                item.getName(),
                item.getSize(),
                response
        );
    }

    public void trash(UUID id, UUID ownerId) {
        itemService.trash(id, ownerId);
    }

    /** Backward-compatible alias; user deletes now move items to Bin. */
    public void delete(UUID id, UUID ownerId) {
        itemService.delete(id, ownerId);
    }

    public List<DriveItem> listBin(UUID ownerId) {
        return itemService.listBin(ownerId);
    }

    public void restore(UUID id, UUID ownerId) {
        itemService.restore(id, ownerId);
    }

    public void permanentlyDelete(UUID id, UUID ownerId) {
        List<DriveItem> items = itemService.permanentlyDelete(id, ownerId);
        permanentlyRemoveObjectsAndMetadata(items);
    }

    public void permanentlyDeleteActive(UUID id, UUID ownerId) {
        List<DriveItem> items = itemService.permanentlyDeleteActive(id, ownerId);
        permanentlyRemoveObjectsAndMetadata(items);
    }

    public void emptyBin(UUID ownerId) {
        for (DriveItem root : itemService.listBin(ownerId)) {
            permanentlyDelete(root.getId(), ownerId);
        }
    }

    private void permanentlyRemoveObjectsAndMetadata(List<DriveItem> items) {
        for (DriveItem item : items) {
            if (item.getKind() == DriveItem.Kind.FILE) {
                storageClient.delete(item.getId());
            }
        }
        for (DriveItem item : items) {
            itemService.remove(item.getId(), item.getOwnerId());
        }
    }

    /**
     * Permanently removes items that have remained in Bin for 30 days.
     * Runs hourly; object deletion happens before metadata removal so a
     * temporary storage failure does not silently orphan an R2 object.
     */
    @org.springframework.scheduling.annotation.Scheduled(
            fixedDelayString = "PT1H",
            initialDelayString = "PT5M"
    )
    public void cleanupExpiredTrash() {
        java.time.Instant cutoff = java.time.Instant.now().minus(java.time.Duration.ofDays(30));
        List<DriveItem> expired = itemService.findExpiredTrash(cutoff);
        for (DriveItem item : expired) {
            try {
                if (item.getKind() == DriveItem.Kind.FILE) {
                    storageClient.delete(item.getId());
                }
                itemService.remove(item.getId(), item.getOwnerId());
            } catch (RuntimeException exception) {
                log.warn("Could not clean expired Bin item {}", item.getId(), exception);
            }
        }
    }

    public StorageUsageResponse getStorageUsage(UUID ownerId) {
        return itemService.getStorageUsage(ownerId);
    }
}
