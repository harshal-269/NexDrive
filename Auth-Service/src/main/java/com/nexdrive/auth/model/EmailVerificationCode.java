package com.nexdrive.auth.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "email_verification_codes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_email_verification_email",
                columnNames = "email"
        )
)
public class EmailVerificationCode {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    @Column(nullable = false)
    private Long version;


    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "code_hash", nullable = false, length = 64)
    private String codeHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "resend_available_at", nullable = false)
    private Instant resendAvailableAt;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected EmailVerificationCode() {
    }

    public EmailVerificationCode(
            String email,
            String passwordHash,
            String codeHash,
            Instant expiresAt,
            Instant resendAvailableAt
    ) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
        this.resendAvailableAt = resendAvailableAt;
        this.createdAt = Instant.now();
        this.attempts = 0;
    }

    public void replace(
            String passwordHash,
            String codeHash,
            Instant expiresAt,
            Instant resendAvailableAt
    ) {
        this.passwordHash = passwordHash;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
        this.resendAvailableAt = resendAvailableAt;
        this.attempts = 0;
        this.createdAt = Instant.now();
    }

    public void recordFailedAttempt() {
        this.attempts++;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getResendAvailableAt() {
        return resendAvailableAt;
    }

    public int getAttempts() {
        return attempts;
    }
}
