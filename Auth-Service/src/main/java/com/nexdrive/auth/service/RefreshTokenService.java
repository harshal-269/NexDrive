
package com.nexdrive.auth.service;

import com.nexdrive.auth.model.RefreshToken;
import com.nexdrive.auth.model.User;
import com.nexdrive.auth.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final SecureRandom secureRandom = new SecureRandom();

    private final long idleDays;
    private final long sessionDays;

    public RefreshTokenService(
            RefreshTokenRepository repository,
            @Value("${nexdrive.jwt.refresh-token-idle-days}") long idleDays,
            @Value("${nexdrive.jwt.refresh-token-session-days}") long sessionDays
    ) {
        this.repository = repository;
        this.idleDays = idleDays;
        this.sessionDays = sessionDays;
    }

    @Transactional
    public String create(User user) {

        Instant now = Instant.now();
        Instant sessionExpiry = now.plus(sessionDays, ChronoUnit.DAYS);

        return createToken(
                user,
                UUID.randomUUID(),
                now.plus(idleDays, ChronoUnit.DAYS),
                sessionExpiry
        );
    }

    private String createToken(
            User user,
            UUID familyId,
            Instant expiry,
            Instant sessionExpiry
    ) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        RefreshToken token = new RefreshToken(
                user,
                hash(rawToken),
                familyId,
                expiry.isBefore(sessionExpiry) ? expiry : sessionExpiry,
                sessionExpiry
        );

        repository.save(token);

        return rawToken;
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public RefreshTokenRotation rotate(String rawToken) {

        String tokenHash = hash(rawToken);

        RefreshToken current = repository.findByTokenHash(tokenHash)
                .orElseThrow(() -> unauthorized("Invalid refresh token"));

        Instant now = Instant.now();

        // A previously revoked token being reused is a security event.
        if (current.isRevoked()) {
            revokeFamily(current.getFamilyId());
            throw unauthorized("Refresh token reuse detected");
        }

        if (!now.isBefore(current.getExpiresAt())
                || !now.isBefore(current.getSessionExpiresAt())) {

            repository.revokeIfActive(tokenHash, now, null);

            throw unauthorized("Refresh token expired");
        }

        // Prepare a replacement token before atomically consuming
        // the current token.
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        String replacement = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        String replacementHash = hash(replacement);

        // Only one concurrent request can revoke this active token.
        int updated = repository.revokeIfActive(
                tokenHash,
                now,
                replacementHash
        );

        if (updated != 1) {

            // Reload after the atomic update cleared the persistence context.
            RefreshToken latest = repository.findByTokenHash(tokenHash)
                    .orElseThrow(() -> unauthorized("Invalid refresh token"));

            if (latest.isRevoked()) {
                revokeFamily(latest.getFamilyId());
                throw unauthorized("Refresh token reuse detected");
            }

            throw unauthorized("Refresh token expired or invalid");
        }

        // Same family and absolute session expiry.
        // If this save fails, the transaction rolls back the revocation.
        RefreshToken replacementToken = new RefreshToken(
                current.getUser(),
                replacementHash,
                current.getFamilyId(),
                min(now.plus(idleDays, ChronoUnit.DAYS),
                        current.getSessionExpiresAt()),
                current.getSessionExpiresAt()
        );

        repository.save(replacementToken);

        return new RefreshTokenRotation(current.getUser(), replacement);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void revoke(String rawToken) {

        String tokenHash = hash(rawToken);
        Instant now = Instant.now();

        RefreshToken token = repository.findByTokenHash(tokenHash)
                .orElse(null);

        if (token == null) {
            return;
        }

        // Revoke the family only if this token was still active.
        int updated = repository.revokeIfActive(tokenHash, now, null);

        if (updated == 1) {
            revokeFamily(token.getFamilyId());
        }
    }

    private void revokeFamily(UUID familyId) {
        repository.revokeFamilyIfActive(familyId, Instant.now());
    }

    private Instant min(Instant first, Instant second) {
        return first.isBefore(second) ? first : second;
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to hash refresh token",
                    exception
            );
        }
    }

    private ResponseStatusException unauthorized(String message) {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                message
        );
    }

    public record RefreshTokenRotation(User user, String rawToken) {
    }
}
