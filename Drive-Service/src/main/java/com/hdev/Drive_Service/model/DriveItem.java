
package com.hdev.Drive_Service.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "drive_items",
        indexes = {
                @Index(name = "idx_drive_item_owner_parent", columnList = "owner_id,parent_id"),
                @Index(name = "idx_drive_item_owner_id", columnList = "owner_id,id"),
                @Index(name = "idx_drive_item_status_deleted_at", columnList = "status,deleted_at")
        }
)
public class DriveItem {

    public enum Kind {
        FILE, FOLDER
    }

    public enum Status {
        PENDING, READY, DELETING, TRASHED
    }

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "owner_id")
    private UUID ownerId;

    @Column(name = "parent_id")
    private UUID parentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Kind kind;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    private long size;

    private String mediaType;

    @Column(nullable = false)
    private Instant createAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Version
    private Long version;

    protected DriveItem() {
    }

    public DriveItem(
            String name,
            UUID ownerId,
            UUID parentId,
            Kind kind,
            long size,
            String mediaType
    ) {
        if (ownerId == null) {
            throw new IllegalArgumentException("Owner ID is required");
        }

        this.id = UUID.randomUUID();
        this.name = name;
        this.ownerId = ownerId;
        this.parentId = parentId;
        this.kind = kind;
        this.size = size;
        this.mediaType = mediaType;
        this.status = kind == Kind.FOLDER ? Status.READY : Status.PENDING;
        this.createAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public UUID getParentId() {
        return parentId;
    }

    public void setParentId(UUID parentId) {
        this.parentId = parentId;
    }

    public Kind getKind() {
        return kind;
    }

    public void setKind(Kind kind) {
        this.kind = kind;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public String getMediaType() {
        return mediaType;
    }

    public void setMediaType(String mediaType) {
        this.mediaType = mediaType;
    }

    public Instant getCreateAt() {
        return createAt;
    }

    public void setCreateAt(Instant createAt) {
        this.createAt = createAt;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Instant deletedAt) {
        this.deletedAt = deletedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
