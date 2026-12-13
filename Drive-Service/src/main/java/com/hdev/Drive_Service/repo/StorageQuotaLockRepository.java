package com.hdev.Drive_Service.repo;

import com.hdev.Drive_Service.model.StorageQuotaLock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StorageQuotaLockRepository
        extends JpaRepository<StorageQuotaLock, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select lockRow from StorageQuotaLock lockRow where lockRow.id = :id")
    Optional<StorageQuotaLock> lockById(@Param("id") Integer id);
}
