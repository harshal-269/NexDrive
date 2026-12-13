package com.hdev.Drive_Service.config;

import com.hdev.Drive_Service.model.StorageQuotaLock;
import com.hdev.Drive_Service.repo.StorageQuotaLockRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class StorageQuotaLockInitializer implements ApplicationRunner {

    private final StorageQuotaLockRepository repository;

    public StorageQuotaLockInitializer(StorageQuotaLockRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!repository.existsById(1)) {
            repository.saveAndFlush(
                    new StorageQuotaLock(1, "SERIALIZE_STORAGE_QUOTA_RESERVATIONS")
            );
        }
    }
}
