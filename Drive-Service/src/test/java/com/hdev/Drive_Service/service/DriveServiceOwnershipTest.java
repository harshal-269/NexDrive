package com.hdev.Drive_Service.service;

import com.hdev.Drive_Service.client.StorageClient;
import com.hdev.Drive_Service.model.DriveItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class DriveServiceOwnershipTest {

    private ItemService itemService;
    private StorageClient storageClient;
    private FileValidationService fileValidationService;
    private DriveService driveService;

    @BeforeEach
    void setUp() {
        itemService = mock(ItemService.class);
        storageClient = mock(StorageClient.class);
        fileValidationService = mock(FileValidationService.class);
        driveService = new DriveService(
                itemService,
                storageClient,
                fileValidationService
        );
    }

    @Test
    void downloadNeverCallsStorageWhenOwnerCheckFails() {
        UUID itemId = UUID.randomUUID();
        UUID attackerId = UUID.randomUUID();

        when(itemService.get(itemId, attackerId)).thenThrow(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found")
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> driveService.download(itemId, attackerId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(itemService).get(itemId, attackerId);
        verifyNoInteractions(storageClient);
    }

    @Test
    void deleteNeverCallsStorageWhenOwnerCheckFails() {
        UUID itemId = UUID.randomUUID();
        UUID attackerId = UUID.randomUUID();

        when(itemService.delete(itemId, attackerId)).thenThrow(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found")
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> driveService.delete(itemId, attackerId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(itemService).delete(itemId, attackerId);
        verifyNoInteractions(storageClient);
    }
}
