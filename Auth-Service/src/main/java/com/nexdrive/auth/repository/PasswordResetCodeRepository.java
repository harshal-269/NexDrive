package com.nexdrive.auth.repository;

import com.nexdrive.auth.model.PasswordResetCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PasswordResetCodeRepository
        extends JpaRepository<PasswordResetCode, UUID> {

    Optional<PasswordResetCode> findByEmail(String email);
}