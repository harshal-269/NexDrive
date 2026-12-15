
package com.nexdrive.auth.service;

import com.nexdrive.auth.model.OAuthAuthorizationCode;
import com.nexdrive.auth.model.User;
import com.nexdrive.auth.repository.OAuthAuthorizationCodeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OAuthCodeServiceTest {

    private final OAuthAuthorizationCodeRepository repository =
            mock(OAuthAuthorizationCodeRepository.class);

    private final OAuthCodeService service =
            new OAuthCodeService(repository);

    private final User user =
            new User("oauth-user@nexdrive.test", "password-hash");

    @Test
    void authorizationCodeCanOnlyBeConsumedOnce() {

        OAuthAuthorizationCode code = new OAuthAuthorizationCode(
                user,
                "stored-code-hash",
                Instant.now().plusSeconds(60)
        );

        when(repository.findByHash(anyString()))
                .thenReturn(Optional.of(code));

        when(repository.markUsedIfAvailable(
                anyString(),
                any(Instant.class),
                any(Instant.class)
        )).thenReturn(1, 0);

        // First consumption should succeed.
        assertSame(user, service.consume("valid-oauth-code"));

        // Second consumption should fail.
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.consume("valid-oauth-code")
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verify(repository, times(2)).findByHash(anyString());
        verify(repository, times(2)).markUsedIfAvailable(
                anyString(),
                any(Instant.class),
                any(Instant.class)
        );
    }

    @Test
    void expiredAuthorizationCodeIsRejected() {

        OAuthAuthorizationCode code = new OAuthAuthorizationCode(
                user,
                "stored-code-hash",
                Instant.now().minusSeconds(1)
        );

        when(repository.findByHash(anyString()))
                .thenReturn(Optional.of(code));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.consume("expired-oauth-code")
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verify(repository, never()).markUsedIfAvailable(
                anyString(),
                any(Instant.class),
                any(Instant.class)
        );
    }

    @Test
    void unknownAuthorizationCodeIsRejected() {

        when(repository.findByHash(anyString()))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.consume("unknown-oauth-code")
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verify(repository, never()).markUsedIfAvailable(
                anyString(),
                any(Instant.class),
                any(Instant.class)
        );
    }
}
