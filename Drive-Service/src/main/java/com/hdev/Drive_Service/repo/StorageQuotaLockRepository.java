
package com.hdev.Drive_Service.repo;

import com.hdev.Drive_Service.model.StorageQuotaLock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StorageQuotaLockRepository
        extends JpaRepository<StorageQuotaLock, Integer> {

    /**
     * Acquires the singleton quota lock by updating its version.
     *
     * The database holds the row's write lock until the surrounding
     * transaction completes.
     */
    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query(
            value = """
                    UPDATE storage_quota_lock
                    SET version = COALESCE(version, 0) + 1
                    WHERE id = :id
                    """,
            nativeQuery = true
    )
    int acquireQuotaLock(@Param("id") Integer id);
}
