package com.nexdrive.auth.service;

import com.nexdrive.auth.model.RefreshToken;
import com.nexdrive.auth.model.User;
import com.nexdrive.auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class RefreshTokenServiceTest {

    private final RefreshTokenRepository repository = mock(RefreshTokenRepository.class);
    private final RefreshTokenService service = new RefreshTokenService(repository, 7, 30);
    private final User user = new User("user@nexdrive.test", "password-hash");

    @Test
    void rotateRevokesOldTokenAndCreatesReplacementInSameFamily() {
        UUID familyId = UUID.randomUUID();
        RefreshToken current = activeToken(familyId);
        when(repository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(current));

        RefreshTokenService.RefreshTokenRotation rotation = service.rotate("presented-token");

        assertNotNull(rotation.rawToken());
        assertNotEquals("presented-token", rotation.rawToken());
        assertSame(user, rotation.user());
        assertTrue(current.isRevoked());
        assertNotNull(current.getReplacedByTokenHash());

        verify(repository).save(argThat(saved ->
                saved.getFamilyId().equals(familyId)
                        && saved.getUser() == user
                        && !saved.isRevoked()
        ));
    }

    @Test
    void reuseOfRevokedTokenRevokesEveryStillActiveTokenInItsFamily() {
        UUID familyId = UUID.randomUUID();
        RefreshToken reused = activeToken(familyId);
        reused.revoke("replacement-hash");
        RefreshToken activeDescendant = activeToken(familyId);

        when(repository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(reused));
        when(repository.findAllByFamilyIdForUpdate(familyId))
                .thenReturn(List.of(reused, activeDescendant));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.rotate("replayed-token")
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        assertTrue(activeDescendant.isRevoked());
        verify(repository, never()).save(any(RefreshToken.class));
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
        when(repository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(expired));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.rotate("expired-token")
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        assertTrue(expired.isRevoked());
        verify(repository, never()).save(any(RefreshToken.class));
    }

    @Test
    void logoutRevokesTheEntireTokenFamily() {
        UUID familyId = UUID.randomUUID();
        RefreshToken presented = activeToken(familyId);
        RefreshToken anotherSessionToken = activeToken(familyId);

        when(repository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(presented));
        when(repository.findAllByFamilyIdForUpdate(familyId))
                .thenReturn(List.of(presented, anotherSessionToken));

        service.revoke("logout-token");

        assertTrue(presented.isRevoked());
        assertTrue(anotherSessionToken.isRevoked());
    }

    @Test
    void unknownRefreshTokenIsRejected() {
        when(repository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.rotate("unknown-token")
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    private RefreshToken activeToken(UUID familyId) {
        Instant now = Instant.now();
        return new RefreshToken(
                user,
                UUID.randomUUID().toString().replace("-", "").repeat(2),
                familyId,
                now.plus(7, ChronoUnit.DAYS),
                now.plus(30, ChronoUnit.DAYS)
        );
    }
}
