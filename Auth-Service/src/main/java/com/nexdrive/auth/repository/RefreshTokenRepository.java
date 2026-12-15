
package com.nexdrive.auth.repository;

import com.nexdrive.auth.model.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, UUID> {

    @EntityGraph(attributePaths = "user")
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE refresh_tokens
            SET revoked_at = :now,
                replaced_by_token_hash = :replacementHash
            WHERE token_hash = :hash
              AND revoked_at IS NULL
            """, nativeQuery = true)
    int revokeIfActive(
            @Param("hash") String hash,
            @Param("now") Instant now,
            @Param("replacementHash") String replacementHash
    );

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE refresh_tokens
            SET revoked_at = :now
            WHERE family_id = :familyId
              AND revoked_at IS NULL
            """, nativeQuery = true)
    int revokeFamilyIfActive(
            @Param("familyId") UUID familyId,
            @Param("now") Instant now
    );

    List<RefreshToken> findAllByUserId(UUID userId);
}
