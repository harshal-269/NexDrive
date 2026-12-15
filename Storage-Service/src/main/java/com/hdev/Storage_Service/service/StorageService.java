
package com.hdev.Storage_Service.service;

import com.hdev.Storage_Service.repo.ObjectStorage;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Service
public class StorageService {

    private final ObjectStorage store;

    public StorageService(ObjectStorage store) {
        this.store = store;
    }

    public void put(UUID id, MultipartFile file) throws IOException {
        try (var input = file.getInputStream()) {
            store.put(id, input);
        }
    }

    public Resource get(UUID id) throws IOException {
        return store.get(id);
    }

    public void delete(UUID id) throws IOException {
        store.delete(id);
    }
}
