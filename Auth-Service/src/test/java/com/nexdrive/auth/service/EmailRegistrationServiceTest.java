
package com.nexdrive.auth.service;

import com.nexdrive.auth.dto.RegisterRequest;
import com.nexdrive.auth.model.EmailVerificationCode;
import com.nexdrive.auth.repository.EmailVerificationCodeRepository;
import com.nexdrive.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmailRegistrationServiceTest {

    private EmailVerificationCodeRepository verificationRepository;
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private EmailDeliveryService emailDeliveryService;
    private EmailRegistrationService service;

    @BeforeEach
    void setUp() {
        verificationRepository = mock(EmailVerificationCodeRepository.class);
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        emailDeliveryService = mock(EmailDeliveryService.class);

        service = new EmailRegistrationService(
                verificationRepository,
                userRepository,
                passwordEncoder,
                emailDeliveryService,
                mock(JwtService.class),
                mock(RefreshTokenService.class),
                "test-only-otp-pepper"
        );
    }

    @Test
    void registrationSendsCodeAndPersistsPendingRegistration() {
        when(userRepository.existsByEmail("new@nexdrive.test"))
                .thenReturn(false);

        when(verificationRepository.findByEmail("new@nexdrive.test"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode("strong-password"))
                .thenReturn("encoded-password");

        service.startRegistration(
                new RegisterRequest("New@NexDrive.test", "strong-password")
        );

        verify(verificationRepository)
                .saveAndFlush(any(EmailVerificationCode.class));

        verify(emailDeliveryService)
                .sendVerificationCode(
                        eq("new@nexdrive.test"),
                        matches("\\d{6}")
                );
    }

    @Test
    void registrationRejectsAnExistingAccountInsteadOfSilentlyReturning() {
        when(userRepository.existsByEmail("existing@nexdrive.test"))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.startRegistration(
                        new RegisterRequest(
                                "existing@nexdrive.test",
                                "strong-password"
                        )
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verifyNoInteractions(emailDeliveryService);
        verify(verificationRepository, never()).saveAndFlush(any());
    }

    @Test
    void registrationEnforcesResendCooldown() {
        when(userRepository.existsByEmail("pending@nexdrive.test"))
                .thenReturn(false);

        EmailVerificationCode pending = new EmailVerificationCode(
                "pending@nexdrive.test",
                "encoded-password",
                "stored-hash",
                Instant.now().plusSeconds(300),
                Instant.now().plusSeconds(60)
        );

        when(verificationRepository.findByEmail("pending@nexdrive.test"))
                .thenReturn(Optional.of(pending));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.startRegistration(
                        new RegisterRequest(
                                "pending@nexdrive.test",
                                "strong-password"
                        )
                )
        );

        assertEquals(
                HttpStatus.TOO_MANY_REQUESTS,
                exception.getStatusCode()
        );

        verifyNoInteractions(emailDeliveryService);
    }

    @Test
    void resendRejectsWhenNoRegistrationIsPending() {
        when(userRepository.existsByEmail("unknown@nexdrive.test"))
                .thenReturn(false);

        when(verificationRepository.findByEmail("unknown@nexdrive.test"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.resendCode("unknown@nexdrive.test")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verifyNoInteractions(emailDeliveryService);
    }
}
