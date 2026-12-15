
package com.hdev.Drive_Service.service;

import com.hdev.Drive_Service.model.DriveItem;
import com.hdev.Drive_Service.repo.ItemRepository;
import com.hdev.Drive_Service.repo.StorageQuotaLockRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.hdev.Drive_Service.dto.StorageUsageResponse;

import java.util.List;
import java.util.UUID;

@Service
public class ItemService {

    private final ItemRepository itemRepository;
    private final StorageQuotaLockRepository quotaLockRepository;
    private final long storageQuotaBytes;

    public ItemService(
            ItemRepository itemRepository,
            StorageQuotaLockRepository quotaLockRepository,
            @Value("${nexdrive.storage.quota-bytes:524288000}") long storageQuotaBytes
    ) {
        this.itemRepository = itemRepository;
        this.quotaLockRepository = quotaLockRepository;
        this.storageQuotaBytes = storageQuotaBytes;
    }

    @Transactional
    public DriveItem create(
            String name,
            UUID ownerId,
            UUID parentId,
            DriveItem.Kind kind,
            long size,
            String mediaType
    ) {
        validateName(name);
        requireOwner(ownerId);

        if (size < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File size cannot be negative"
            );
        }

        if (parentId != null) {
            DriveItem parent = lockItemByIdAndOwnerId(parentId, ownerId);

            if (parent.getStatus() != DriveItem.Status.READY) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Parent folder is not available"
                );
            }

            if (parent.getKind() != DriveItem.Kind.FOLDER) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Parent must be a folder"
                );
            }
        }

        if (kind == DriveItem.Kind.FILE) {
            reserveStorageQuota(ownerId, size);
        }

        DriveItem item = new DriveItem(
                name,
                ownerId,
                parentId,
                kind,
                size,
                mediaType
        );

        return itemRepository.saveAndFlush(item);
    }

    /**
     * Returns the total file storage currently recorded for an owner.
     * PENDING and DELETING file records remain included until removed.
     */
    @Transactional
    public long getStorageUsageBytes(UUID ownerId) {
        requireOwner(ownerId);

        Long usage = itemRepository.sumFileSizesByOwner(
                ownerId,
                DriveItem.Kind.FILE
        );

        return usage == null ? 0L : usage;
    }

    /**
     * The singleton lock serializes quota checks and metadata reservations.
     * PENDING rows are included in usage, so concurrent uploads cannot
     * reserve the same free capacity.
     */

    private void reserveStorageQuota(UUID ownerId, long requestedBytes) {

        int lockedRows = quotaLockRepository.acquireQuotaLock(1);

        if (lockedRows != 1) {
            throw new IllegalStateException(
                    "Storage quota lock is not initialized"
            );
        }

        Long usage = itemRepository.sumFileSizesByOwner(
                ownerId,
                DriveItem.Kind.FILE
        );

        long currentUsage = usage == null ? 0L : usage;

        if (requestedBytes > storageQuotaBytes
                || currentUsage > storageQuotaBytes - requestedBytes) {

            long availableBytes = Math.max(
                    0L,
                    storageQuotaBytes - currentUsage
            );

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Storage quota exceeded. Available: "
                            + availableBytes + " bytes; requested: "
                            + requestedBytes + " bytes."
            );
        }
    }


    @Transactional
    public List<DriveItem> list(UUID parentId, UUID ownerId) {
        requireOwner(ownerId);

        if (parentId != null) {
            DriveItem parent = get(parentId, ownerId);

            if (parent.getKind() != DriveItem.Kind.FOLDER) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Parent must be a folder"
                );
            }
        }

        return itemRepository
                .findByParentIdAndOwnerIdAndStatusOrderByNameAsc(
                        parentId,
                        ownerId,
                        DriveItem.Status.READY
                );
    }

    @Transactional
    public DriveItem get(UUID id, UUID ownerId) {
        requireOwner(ownerId);

        DriveItem item = itemRepository
                .findByIdAndOwnerId(id, ownerId)
                .orElseThrow(ItemService::missing);

        if (item.getStatus() != DriveItem.Status.READY) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Item is not ready"
            );
        }

        return item;
    }

    @Transactional
    public DriveItem ready(UUID id, UUID ownerId) {
        requireOwner(ownerId);

        DriveItem item = lockItemByIdAndOwnerId(id, ownerId);

        if (item.getStatus() != DriveItem.Status.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Upload is no longer pending"
            );
        }

        item.setStatus(DriveItem.Status.READY);
        return item;
    }

    @Transactional
    public DriveItem delete(UUID id, UUID ownerId) {
        requireOwner(ownerId);

        DriveItem item = lockItemByIdAndOwnerId(id, ownerId);

        if (item.getStatus() == DriveItem.Status.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Upload is pending"
            );
        }

        if (item.getKind() == DriveItem.Kind.FOLDER
                && itemRepository.existsByParentIdAndOwnerId(id, ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Folder is not empty"
            );
        }

        item.setStatus(DriveItem.Status.DELETING);
        return item;
    }

    @Transactional
    public void remove(UUID id, UUID ownerId) {
        requireOwner(ownerId);

        itemRepository.deleteByIdAndOwnerId(id, ownerId);
    }

    private DriveItem lockItemByIdAndOwnerId(UUID id, UUID ownerId) {

        int lockedRows = itemRepository.acquireItemLock(id, ownerId);

        if (lockedRows != 1) {
            throw missing();
        }

        return itemRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(ItemService::missing);
    }

    private static void validateName(String name) {
        if (name == null
                || name.isBlank()
                || name.length() > 255
                || name.equals(".")
                || name.equals("..")
                || name.contains("/")
                || name.contains("\\")
                || name.chars().anyMatch(Character::isISOControl)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Use a proper name"
            );
        }
    }

    private static void requireOwner(UUID ownerId) {
        if (ownerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user is required"
            );
        }
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Item not found"
        );
    }

    public StorageUsageResponse getStorageUsage(UUID ownerId) {
        requireOwner(ownerId);

        Long total = itemRepository.sumFileSizesByOwner(
                ownerId,
                DriveItem.Kind.FILE
        );

        long usedBytes = total == null ? 0L : total;

        long availableBytes = Math.max(
                0L,
                storageQuotaBytes - usedBytes
        );

        double usagePercentage = storageQuotaBytes <= 0
                ? 0.0
                : Math.min(
                100.0,
                (usedBytes * 100.0) / storageQuotaBytes
        );

        return new StorageUsageResponse(
                usedBytes,
                storageQuotaBytes,
                availableBytes,
                usagePercentage
        );
    }

}
