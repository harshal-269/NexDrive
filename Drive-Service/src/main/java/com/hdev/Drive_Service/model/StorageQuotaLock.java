
package com.hdev.Drive_Service.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * A singleton database row used to serialize storage quota reservations.
 */
@Entity
@Table(name = "storage_quota_lock")
public class StorageQuotaLock {

    @Id
    private Integer id;

    @Column(nullable = false)
    private String purpose;

    @Version
    private Long version;

    protected StorageQuotaLock() {
    }

    public StorageQuotaLock(Integer id, String purpose) {
        this.id = id;
        this.purpose = purpose;
    }

    public Integer getId() {
        return id;
    }

    public String getPurpose() {
        return purpose;
    }

    public Long getVersion() {
        return version;
    }
}
