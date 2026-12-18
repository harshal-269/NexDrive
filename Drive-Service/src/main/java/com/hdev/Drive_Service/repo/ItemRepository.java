
package com.hdev.Drive_Service.repo;

import com.hdev.Drive_Service.model.DriveItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemRepository extends JpaRepository<DriveItem, UUID> {

    List<DriveItem> findByParentIdAndOwnerIdAndStatusOrderByNameAsc(
            UUID parentId,
            UUID ownerId,
            DriveItem.Status status
    );

    boolean existsByParentIdAndOwnerId(UUID parentId, UUID ownerId);

    List<DriveItem> findByOwnerId(UUID ownerId);

    List<DriveItem> findByOwnerIdAndStatusOrderByDeletedAtDesc(
            UUID ownerId,
            DriveItem.Status status
    );

    List<DriveItem> findByStatusAndDeletedAtBefore(
            DriveItem.Status status,
            java.time.Instant cutoff
    );

    Optional<DriveItem> findByIdAndOwnerId(UUID id, UUID ownerId);

    @Query("""
            select coalesce(sum(i.size), 0)
            from DriveItem i
            where i.ownerId = :ownerId
              and i.kind = :kind
            """)
    Long sumFileSizesByOwner(
            @Param("ownerId") UUID ownerId,
            @Param("kind") DriveItem.Kind kind
    );

    /**
     * Acquires a write lock on the item by incrementing its version.
     */
    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query(
            value = """
                    UPDATE drive_items
                    SET version = COALESCE(version, 0) + 1
                    WHERE id = :id
                      AND owner_id = :ownerId
                    """,
            nativeQuery = true
    )
    int acquireItemLock(
            @Param("id") UUID id,
            @Param("ownerId") UUID ownerId
    );

    void deleteByIdAndOwnerId(UUID id, UUID ownerId);
}
