
package com.nexdrive.auth.repository;

import com.nexdrive.auth.model.RefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select t from RefreshToken t
            join fetch t.user
            where t.tokenHash = :hash
            """)
    Optional<RefreshToken> findByTokenHashForUpdate(
            @Param("hash") String hash
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select t from RefreshToken t
            where t.familyId = :familyId
            """)
    List<RefreshToken> findAllByFamilyIdForUpdate(
            @Param("familyId") UUID familyId
    );

    List<RefreshToken> findAllByUserId(UUID userId);
}
