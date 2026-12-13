package com.hdev.Drive_Service.service;

import com.hdev.Drive_Service.model.DriveItem;
import com.hdev.Drive_Service.repo.ItemRepository;
import com.hdev.Drive_Service.repo.StorageQuotaLockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ItemServiceOwnershipTest {

    private ItemRepository itemRepository;
    private StorageQuotaLockRepository quotaLockRepository;
    private ItemService itemService;

    @BeforeEach
    void setUp() {
        itemRepository = mock(ItemRepository.class);
        quotaLockRepository = mock(StorageQuotaLockRepository.class);
        itemService = new ItemService(itemRepository, quotaLockRepository, 524_288_000L);
    }

    @Test
    void getReturnsNotFoundWhenItemBelongsToAnotherUser() {
        UUID itemId = UUID.randomUUID();
        UUID attackerId = UUID.randomUUID();

        when(itemRepository.findByIdAndOwnerId(itemId, attackerId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.get(itemId, attackerId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(itemRepository).findByIdAndOwnerId(itemId, attackerId);
        verifyNoMoreInteractions(itemRepository);
    }

    @Test
    void listDoesNotExposeContentsOfAnotherUsersFolder() {
        UUID foreignFolderId = UUID.randomUUID();
        UUID attackerId = UUID.randomUUID();

        when(itemRepository.findByIdAndOwnerId(foreignFolderId, attackerId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.list(foreignFolderId, attackerId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(itemRepository).findByIdAndOwnerId(foreignFolderId, attackerId);
        verify(itemRepository, never())
                .findByParentIdAndOwnerIdAndStatusOrderByNameAsc(
                        any(), any(), any()
                );
    }

    @Test
    void createRejectsAnotherUsersFolderAsParent() {
        UUID foreignFolderId = UUID.randomUUID();
        UUID attackerId = UUID.randomUUID();

        when(itemRepository.lockByIdAndOwnerId(foreignFolderId, attackerId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.create(
                        "malicious-child",
                        attackerId,
                        foreignFolderId,
                        DriveItem.Kind.FOLDER,
                        0,
                        null
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(itemRepository).lockByIdAndOwnerId(foreignFolderId, attackerId);
        verify(itemRepository, never()).saveAndFlush(any(DriveItem.class));
    }

    @Test
    void deleteRejectsAnotherUsersItem() {
        UUID foreignItemId = UUID.randomUUID();
        UUID attackerId = UUID.randomUUID();

        when(itemRepository.lockByIdAndOwnerId(foreignItemId, attackerId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.delete(foreignItemId, attackerId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(itemRepository).lockByIdAndOwnerId(foreignItemId, attackerId);
        verify(itemRepository, never()).deleteByIdAndOwnerId(any(), any());
    }

    @Test
    void rejectsOperationsWithoutAnOwnerId() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.get(UUID.randomUUID(), null)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verifyNoInteractions(itemRepository, quotaLockRepository);
    }

    @Test
    void getRejectsItemsThatAreNotReady() {
        UUID ownerId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        DriveItem pendingFile = new DriveItem(
                "pending.pdf",
                ownerId,
                null,
                DriveItem.Kind.FILE,
                10,
                "application/pdf"
        );

        when(itemRepository.findByIdAndOwnerId(itemId, ownerId))
                .thenReturn(Optional.of(pendingFile));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.get(itemId, ownerId)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }
}
