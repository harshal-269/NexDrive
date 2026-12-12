
package com.nexdrive.auth.repository;

import com.nexdrive.auth.model.OAuthAuthorizationCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface OAuthAuthorizationCodeRepository
        extends JpaRepository<OAuthAuthorizationCode, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select c from OAuthAuthorizationCode c
            join fetch c.user
            where c.codeHash = :hash
            """)
    Optional<OAuthAuthorizationCode> findByHashForUpdate(
            @Param("hash") String hash
    );
}
