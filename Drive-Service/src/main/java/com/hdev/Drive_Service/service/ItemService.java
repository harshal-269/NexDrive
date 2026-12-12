
package com.hdev.Drive_Service.service;

import com.hdev.Drive_Service.model.DriveItem;
import com.hdev.Drive_Service.repo.ItemRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class ItemService {

    private final ItemRepository itemRepository;

    public ItemService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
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

        if (parentId != null) {
            DriveItem parent = get(parentId, ownerId);

            if (parent.getKind() != DriveItem.Kind.FOLDER) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Parent must be a folder"
                );
            }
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

        DriveItem item = itemRepository
                .lockByIdAndOwnerId(id, ownerId)
                .orElseThrow(ItemService::missing);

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

        DriveItem item = itemRepository
                .lockByIdAndOwnerId(id, ownerId)
                .orElseThrow(ItemService::missing);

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
}
