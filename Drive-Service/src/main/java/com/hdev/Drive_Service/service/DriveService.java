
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

    public void delete(UUID id, UUID ownerId) {
        DriveItem item = itemService.delete(id, ownerId);

        try {
            if (item.getKind() == DriveItem.Kind.FILE) {
                storageClient.delete(id);
            }

            itemService.remove(item.getId(), ownerId);

        } catch (RuntimeException e) {
            log.error("Could not delete Drive item {}", id, e);
            throw e;
        }
    }

    public StorageUsageResponse getStorageUsage(UUID ownerId) {
        return itemService.getStorageUsage(ownerId);
    }
}
