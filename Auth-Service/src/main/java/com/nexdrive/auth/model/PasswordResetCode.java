
package com.nexdrive.auth.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Version;

@Entity
@Table(
        name = "password_reset_codes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_password_reset_email",
                columnNames = "email"
        )
)
public class PasswordResetCode {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 254)
    private String email;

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

    @Version
    private Long version;

    protected PasswordResetCode() {}

    public PasswordResetCode(
            String email,
            String codeHash,
            Instant expiresAt,
            Instant resendAvailableAt
    ) {
        this.email = email;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
        this.resendAvailableAt = resendAvailableAt;
        this.createdAt = Instant.now();
        this.attempts = 0;
    }

    public void replace(
            String codeHash,
            Instant expiresAt,
            Instant resendAvailableAt
    ) {
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
        this.resendAvailableAt = resendAvailableAt;
        this.createdAt = Instant.now();
        this.attempts = 0;
    }

    public void recordFailedAttempt() {
        attempts++;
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
