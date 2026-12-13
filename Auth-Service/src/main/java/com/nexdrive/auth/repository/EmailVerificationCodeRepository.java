package com.nexdrive.auth.repository;

import com.nexdrive.auth.model.EmailVerificationCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface EmailVerificationCodeRepository
        extends JpaRepository<EmailVerificationCode, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select v from EmailVerificationCode v
            where v.email = :email
            """)
    Optional<EmailVerificationCode> findByEmailForUpdate(
            @Param("email") String email
    );
}
