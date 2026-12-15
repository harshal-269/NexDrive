
package com.nexdrive.auth.service;

import com.nexdrive.auth.model.RefreshToken;
import com.nexdrive.auth.model.User;
import com.nexdrive.auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RefreshTokenServiceTest {

    private final RefreshTokenRepository repository =
            mock(RefreshTokenRepository.class);

    private final RefreshTokenService service =
            new RefreshTokenService(repository, 7, 30);

    private final User user =
            new User("user@nexdrive.test", "password-hash");

    @Test
    void rotateRevokesOldTokenAndCreatesReplacementInSameFamily() {

        UUID familyId = UUID.randomUUID();
        RefreshToken current = activeToken(familyId);

        when(repository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(current));

        when(repository.revokeIfActive(
                anyString(),
                any(Instant.class),
                anyString()
        )).thenReturn(1);

        RefreshTokenService.RefreshTokenRotation rotation =
                service.rotate("presented-token");

        assertNotNull(rotation.rawToken());
        assertNotEquals("presented-token", rotation.rawToken());
        assertSame(user, rotation.user());

        verify(repository).revokeIfActive(
                anyString(),
                any(Instant.class),
                anyString()
        );

        verify(repository).save(argThat(saved ->
                saved.getFamilyId().equals(familyId)
                        && saved.getUser() == user
                        && !saved.isRevoked()
                        && saved.getReplacedByTokenHash() == null
        ));
    }

    @Test
    void reuseOfRevokedTokenRevokesEveryStillActiveTokenInItsFamily() {

        UUID familyId = UUID.randomUUID();

        RefreshToken reused = activeToken(familyId);
        reused.revoke("replacement-hash");

        when(repository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(reused));

        when(repository.revokeFamilyIfActive(
                eq(familyId),
                any(Instant.class)
        )).thenReturn(1);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.rotate("replayed-token")
        );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatusCode()
        );

        verify(repository).revokeFamilyIfActive(
                eq(familyId),
                any(Instant.class)
        );

        verify(repository, never()).save(any(RefreshToken.class));

        verify(repository, never()).revokeIfActive(
                anyString(),
                any(Instant.class),
                any()
        );
    }

    @Test
    void expiredTokenIsRevokedAndCannotBeRotated() {

        RefreshToken expired = new RefreshToken(
                user,
                "stored-hash",
                UUID.randomUUID(),
                Instant.now().minus(1, ChronoUnit.MINUTES),
                Instant.now().plus(1, ChronoUnit.DAYS)
        );

        when(repository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(expired));

        when(repository.revokeIfActive(
                anyString(),
                any(Instant.class),
                isNull()
        )).thenReturn(1);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.rotate("expired-token")
        );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatusCode()
        );

        verify(repository).revokeIfActive(
                anyString(),
                any(Instant.class),
                isNull()
        );

        verify(repository, never()).save(any(RefreshToken.class));
    }

    @Test
    void concurrentRotationThatLosesAtomicUpdateIsRejected() {

        UUID familyId = UUID.randomUUID();

        RefreshToken current = activeToken(familyId);

        RefreshToken revoked = activeToken(familyId);
        revoked.revoke("another-replacement-hash");

        // First lookup returns active token.
        // Second lookup returns the token consumed by another request.
        when(repository.findByTokenHash(anyString()))
                .thenReturn(
                        Optional.of(current),
                        Optional.of(revoked)
                );

        // Another concurrent request already consumed this token.
        when(repository.revokeIfActive(
                anyString(),
                any(Instant.class),
                anyString()
        )).thenReturn(0);

        when(repository.revokeFamilyIfActive(
                eq(familyId),
                any(Instant.class)
        )).thenReturn(1);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.rotate("concurrent-token")
        );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatusCode()
        );

        verify(repository, times(2))
                .findByTokenHash(anyString());

        verify(repository).revokeFamilyIfActive(
                eq(familyId),
                any(Instant.class)
        );

        verify(repository, never()).save(any(RefreshToken.class));
    }

    @Test
    void logoutRevokesTheTokenAndItsFamily() {

        UUID familyId = UUID.randomUUID();
        RefreshToken presented = activeToken(familyId);

        when(repository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(presented));

        when(repository.revokeIfActive(
                anyString(),
                any(Instant.class),
                isNull()
        )).thenReturn(1);

        service.revoke("logout-token");

        verify(repository).revokeIfActive(
                anyString(),
                any(Instant.class),
                isNull()
        );

        verify(repository).revokeFamilyIfActive(
                eq(familyId),
                any(Instant.class)
        );
    }

    @Test
    void unknownRefreshTokenIsRejected() {

        when(repository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.rotate("unknown-token")
        );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatusCode()
        );

        verify(repository, never()).revokeIfActive(
                anyString(),
                any(Instant.class),
                any()
        );

        verify(repository, never()).save(any(RefreshToken.class));
    }

    private RefreshToken activeToken(UUID familyId) {

        Instant now = Instant.now();

        return new RefreshToken(
                user,
                UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .repeat(2),
                familyId,
                now.plus(7, ChronoUnit.DAYS),
                now.plus(30, ChronoUnit.DAYS)
        );
    }
}
