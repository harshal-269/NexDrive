
package com.nexdrive.auth.repository;

import com.nexdrive.auth.model.OAuthAuthorizationCode;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OAuthAuthorizationCodeRepository
        extends JpaRepository<OAuthAuthorizationCode, UUID> {

    @Query("""
            select c from OAuthAuthorizationCode c
            join fetch c.user
            where c.codeHash = :hash
            """)
    Optional<OAuthAuthorizationCode> findByHash(
            @Param("hash") String hash
    );

    @Modifying(flushAutomatically = true)
    @Query("""
            update OAuthAuthorizationCode c
            set c.usedAt = :usedAt
            where c.codeHash = :hash
              and c.usedAt is null
              and c.expiresAt > :now
            """)
    int markUsedIfAvailable(
            @Param("hash") String hash,
            @Param("usedAt") Instant usedAt,
            @Param("now") Instant now
    );
}
