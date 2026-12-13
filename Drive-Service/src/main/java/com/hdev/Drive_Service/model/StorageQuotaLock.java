package com.hdev.Drive_Service.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A single database row used to serialize quota reservations.
 * This avoids concurrent uploads both observing the same free space.
 */
@Entity
@Table(name = "storage_quota_lock")
public class StorageQuotaLock {

    @Id
    private Integer id;

    @Column(nullable = false)
    private String purpose;

    protected StorageQuotaLock() {
    }

    public StorageQuotaLock(Integer id, String purpose) {
        this.id = id;
        this.purpose = purpose;
    }

    public Integer getId() {
        return id;
    }
}
