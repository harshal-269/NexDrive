package com.hdev.Drive_Service.repo;

import com.hdev.Drive_Service.model.DriveItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select i from DriveItem i
            where i.id = :id and i.ownerId = :ownerId
            """)
    Optional<DriveItem> lockByIdAndOwnerId(
            @Param("id") UUID id,
            @Param("ownerId") UUID ownerId
    );

    void deleteByIdAndOwnerId(UUID id, UUID ownerId);
}
