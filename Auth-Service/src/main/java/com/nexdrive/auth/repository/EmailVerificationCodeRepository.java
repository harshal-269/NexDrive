
package com.nexdrive.auth.repository;

import com.nexdrive.auth.model.EmailVerificationCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmailVerificationCodeRepository
        extends JpaRepository<EmailVerificationCode, UUID> {

    Optional<EmailVerificationCode> findByEmail(String email);
}
