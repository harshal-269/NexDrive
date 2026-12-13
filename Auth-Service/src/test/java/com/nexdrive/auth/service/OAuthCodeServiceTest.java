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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class OAuthCodeServiceTest {

    private final OAuthAuthorizationCodeRepository repository =
            mock(OAuthAuthorizationCodeRepository.class);
    private final OAuthCodeService service = new OAuthCodeService(repository);
    private final User user = new User("oauth-user@nexdrive.test", "password-hash");

    @Test
    void authorizationCodeCanOnlyBeConsumedOnce() {
        OAuthAuthorizationCode code = new OAuthAuthorizationCode(
                user,
                "stored-code-hash",
                Instant.now().plusSeconds(60)
        );
        when(repository.findByHashForUpdate(anyString())).thenReturn(Optional.of(code));

        assertSame(user, service.consume("valid-oauth-code"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.consume("valid-oauth-code")
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verify(repository, times(2)).findByHashForUpdate(anyString());
    }

    @Test
    void expiredAuthorizationCodeIsRejected() {
        OAuthAuthorizationCode code = new OAuthAuthorizationCode(
                user,
                "stored-code-hash",
                Instant.now().minusSeconds(1)
        );
        when(repository.findByHashForUpdate(anyString())).thenReturn(Optional.of(code));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.consume("expired-oauth-code")
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    @Test
    void unknownAuthorizationCodeIsRejected() {
        when(repository.findByHashForUpdate(anyString())).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.consume("unknown-oauth-code")
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }
}
