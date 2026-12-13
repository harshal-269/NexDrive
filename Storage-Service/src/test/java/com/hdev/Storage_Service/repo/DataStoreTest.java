package com.hdev.Storage_Service.repo;

import com.hdev.Storage_Service.config.StorageProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DataStoreTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void storesReadsAndDeletesObjectByUuid() throws Exception {
        DataStore store = new DataStore(new StorageProperties(
                temporaryDirectory.resolve("objects").toString()
        ));
        UUID id = UUID.randomUUID();
        byte[] content = "NexDrive secure storage".getBytes();

        store.put(id, new ByteArrayInputStream(content));

        Resource resource = store.get(id);
        assertArrayEquals(content, resource.getInputStream().readAllBytes());

        store.delete(id);
        assertThrows(ResponseStatusException.class, () -> store.get(id));
    }

    @Test
    void rejectsDuplicateObjectInsteadOfOverwriting() throws Exception {
        DataStore store = new DataStore(new StorageProperties(
                temporaryDirectory.resolve("objects").toString()
        ));
        UUID id = UUID.randomUUID();

        store.put(id, new ByteArrayInputStream("original".getBytes()));

        assertThrows(IOException.class,
                () -> store.put(id, new ByteArrayInputStream("replacement".getBytes())));

        assertEquals("original",
                new String(store.get(id).getInputStream().readAllBytes()));
    }

    @Test
    void refusesToReadOrDeleteSymbolicLinkTargets() throws Exception {
        Path objects = temporaryDirectory.resolve("objects");
        DataStore store = new DataStore(new StorageProperties(objects.toString()));
        Path outside = temporaryDirectory.resolve("outside.txt");
        Files.writeString(outside, "must remain private");

        UUID id = UUID.randomUUID();
        Path link = objects.resolve(id.toString());

        try {
            Files.createSymbolicLink(link, outside);
        } catch (UnsupportedOperationException | IOException | SecurityException exception) {
            org.junit.jupiter.api.Assumptions.abort(
                    "Symbolic links are not supported in this test environment"
            );
        }

        assertThrows(ResponseStatusException.class, () -> store.get(id));
        assertThrows(IOException.class, () -> store.delete(id));
        assertEquals("must remain private", Files.readString(outside));
    }

    @Test
    void refusesToWriteWhenObjectPathIsAnExistingSymbolicLink() throws Exception {
        Path objects = temporaryDirectory.resolve("objects");
        DataStore store = new DataStore(new StorageProperties(objects.toString()));
        Path outside = temporaryDirectory.resolve("outside.txt");
        Files.writeString(outside, "original");

        UUID id = UUID.randomUUID();
        Path link = objects.resolve(id.toString());

        try {
            Files.createSymbolicLink(link, outside);
        } catch (UnsupportedOperationException | IOException | SecurityException exception) {
            org.junit.jupiter.api.Assumptions.abort(
                    "Symbolic links are not supported in this test environment"
            );
        }

        assertThrows(IOException.class,
                () -> store.put(id, new ByteArrayInputStream("replacement".getBytes())));
        assertEquals("original", Files.readString(outside));
    }

    @Test
    void rejectsNullObjectId() throws Exception {
        DataStore store = new DataStore(new StorageProperties(
                temporaryDirectory.resolve("objects").toString()
        ));

        assertThrows(ResponseStatusException.class, () -> store.get(null));
    }
}
