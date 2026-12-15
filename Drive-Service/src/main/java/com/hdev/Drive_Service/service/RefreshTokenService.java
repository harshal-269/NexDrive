
package com.hdev.Drive_Service.service;

import com.hdev.Drive_Service.model.RefreshToken;
import com.hdev.Drive_Service.model.User;
import com.hdev.Drive_Service.repo.RefreshTokenRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private static final long IDLE_DAYS = 7;
    private static final long SESSION_DAYS = 30;

    private final RefreshTokenRepository repository;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public String createSession(User user) {

        Instant now = Instant.now();
        UUID familyId = UUID.randomUUID();

        String rawToken = generateRawToken();

        RefreshToken token = new RefreshToken(
                user,
                hashToken(rawToken),
                familyId,
                now.plus(IDLE_DAYS, ChronoUnit.DAYS),
                now.plus(SESSION_DAYS, ChronoUnit.DAYS)
        );

        repository.save(token);

        return rawToken;
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public RefreshTokenRotation rotate(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw unauthorized();
        }

        String oldHash = hashToken(rawToken);

        RefreshToken oldToken = repository
                .findByTokenHash(oldHash)
                .orElseThrow(RefreshTokenService::unauthorized);

        if (oldToken.isRevoked()) {
            revokeFamily(oldToken.getFamilyId());

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token reuse detected. Session revoked."
            );
        }

        Instant now = Instant.now();

        if (now.isAfter(oldToken.getExpiresAt())
                || now.isAfter(oldToken.getSessionExpiresAt())) {

            repository.revokeIfActive(oldHash, now);
            throw unauthorized();
        }

        String newRawToken = generateRawToken();
        String newHash = hashToken(newRawToken);

        int claimed = repository.claimForRotation(
                oldHash,
                newHash,
                now
        );

        if (claimed != 1) {

            // Another request may have rotated this token first.
            RefreshToken currentToken = repository
                    .findByTokenHash(oldHash)
                    .orElseThrow(RefreshTokenService::unauthorized);

            if (currentToken.isRevoked()) {
                revokeFamily(currentToken.getFamilyId());

                throw new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Refresh token reuse detected. Session revoked."
                );
            }

            throw unauthorized();
        }

        RefreshToken newToken = new RefreshToken(
                oldToken.getUser(),
                newHash,
                oldToken.getFamilyId(),
                now.plus(IDLE_DAYS, ChronoUnit.DAYS),
                oldToken.getSessionExpiresAt()
        );

        repository.save(newToken);

        return new RefreshTokenRotation(
                oldToken.getUser(),
                newRawToken
        );
    }

    @Transactional
    public void revoke(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        repository.revokeIfActive(
                hashToken(rawToken),
                Instant.now()
        );
    }

    private void revokeFamily(UUID familyId) {

        repository.revokeActiveFamily(
                familyId,
                Instant.now()
        );
    }

    private String generateRawToken() {

        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable",
                    exception
            );
        }
    }

    private static ResponseStatusException unauthorized() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid or expired refresh token"
        );
    }
}
