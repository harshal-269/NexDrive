
package com.hdev.Drive_Service.repo;

import com.hdev.Drive_Service.model.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, UUID> {

    @Query("""
            select token
            from RefreshToken token
            join fetch token.user
            where token.tokenHash = :tokenHash
            """)
    Optional<RefreshToken> findByTokenHash(
            @Param("tokenHash") String tokenHash
    );

    /**
     * Atomically claims an active token for rotation.
     * Only one concurrent request can update this row.
     */
    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query(value = """
            UPDATE refresh_tokens
            SET revoked_at = :now,
                replaced_by_token_hash = :replacementHash
            WHERE token_hash = :tokenHash
              AND revoked_at IS NULL
            """, nativeQuery = true)
    int claimForRotation(
            @Param("tokenHash") String tokenHash,
            @Param("replacementHash") String replacementHash,
            @Param("now") Instant now
    );

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query(value = """
            UPDATE refresh_tokens
            SET revoked_at = :now
            WHERE token_hash = :tokenHash
              AND revoked_at IS NULL
            """, nativeQuery = true)
    int revokeIfActive(
            @Param("tokenHash") String tokenHash,
            @Param("now") Instant now
    );

    /**
     * Revoke every still-active token belonging to a session family.
     */
    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query(value = """
            UPDATE refresh_tokens
            SET revoked_at = :now
            WHERE family_id = :familyId
              AND revoked_at IS NULL
            """, nativeQuery = true)
    int revokeActiveFamily(
            @Param("familyId") UUID familyId,
            @Param("now") Instant now
    );
}
