package com.nexdrive.auth.service;

import com.nexdrive.auth.dto.AuthResponse;
import com.nexdrive.auth.dto.RegisterRequest;
import com.nexdrive.auth.dto.VerifyEmailOtpRequest;
import com.nexdrive.auth.model.EmailVerificationCode;
import com.nexdrive.auth.model.User;
import com.nexdrive.auth.repository.EmailVerificationCodeRepository;
import com.nexdrive.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class EmailRegistrationService {

    private static final Duration CODE_LIFETIME = Duration.ofMinutes(5);
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    private static final int MAX_ATTEMPTS = 5;

    private final EmailVerificationCodeRepository verificationRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailDeliveryService emailDeliveryService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final String otpPepper;
    private final SecureRandom secureRandom = new SecureRandom();

    public EmailRegistrationService(
            EmailVerificationCodeRepository verificationRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            EmailDeliveryService emailDeliveryService,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            @Value("${nexdrive.email.otp-pepper:}") String otpPepper
    ) {
        this.verificationRepository = verificationRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailDeliveryService = emailDeliveryService;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.otpPepper = otpPepper;
    }

    @Transactional
    public void startRegistration(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        validatePassword(request.password());

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists. Sign in instead, or use Continue with Google if you created the account with Google."
            );
        }

        Instant now = Instant.now();
        EmailVerificationCode pending = verificationRepository
                .findByEmailForUpdate(email)
                .orElse(null);

        if (pending != null && now.isBefore(pending.getResendAvailableAt())) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "A verification code was recently sent. Please wait before requesting another."
            );
        }

        String rawCode = generateCode();
        String passwordHash = passwordEncoder.encode(request.password());
        String codeHash = hashCode(rawCode);

        if (pending == null) {
            pending = new EmailVerificationCode(
                    email,
                    passwordHash,
                    codeHash,
                    now.plus(CODE_LIFETIME),
                    now.plus(RESEND_COOLDOWN)
            );
        } else {
            pending.replace(
                    passwordHash,
                    codeHash,
                    now.plus(CODE_LIFETIME),
                    now.plus(RESEND_COOLDOWN)
            );
        }

        verificationRepository.saveAndFlush(pending);
        emailDeliveryService.sendVerificationCode(email, rawCode);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse verifyRegistration(VerifyEmailOtpRequest request) {
        String email = normalizeEmail(request.email());

        EmailVerificationCode pending = verificationRepository
                .findByEmailForUpdate(email)
                .orElseThrow(this::invalidCode);

        Instant now = Instant.now();

        if (!now.isBefore(pending.getExpiresAt())) {
            verificationRepository.delete(pending);
            throw invalidCode();
        }

        if (pending.getAttempts() >= MAX_ATTEMPTS) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many incorrect verification attempts. Request a new code."
            );
        }

        String suppliedHash = hashCode(request.otp());
        boolean matches = MessageDigest.isEqual(
                suppliedHash.getBytes(StandardCharsets.US_ASCII),
                pending.getCodeHash().getBytes(StandardCharsets.US_ASCII)
        );

        if (!matches) {
            pending.recordFailedAttempt();
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "The verification code is incorrect or expired."
            );
        }

        if (userRepository.existsByEmail(email)) {
            verificationRepository.delete(pending);
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This email is already registered. Please sign in."
            );
        }

        User user = new User(email, pending.getPasswordHash());
        userRepository.saveAndFlush(user);
        verificationRepository.delete(pending);

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.create(user);

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getExpirationSeconds()
        );
    }

    @Transactional
    public void resendCode(String rawEmail) {
        String email = normalizeEmail(rawEmail);

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists. Sign in instead."
            );
        }

        EmailVerificationCode pending = verificationRepository
                .findByEmailForUpdate(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "There is no pending registration for this email. Start registration again."
                ));

        Instant now = Instant.now();
        if (now.isBefore(pending.getResendAvailableAt())) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Please wait until the 60-second resend cooldown has passed."
            );
        }

        String rawCode = generateCode();
        pending.replace(
                pending.getPasswordHash(),
                hashCode(rawCode),
                now.plus(CODE_LIFETIME),
                now.plus(RESEND_COOLDOWN)
        );

        verificationRepository.saveAndFlush(pending);
        emailDeliveryService.sendVerificationCode(email, rawCode);
    }

    private String generateCode() {
        return "%06d".formatted(secureRandom.nextInt(1_000_000));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String hashCode(String code) {
        if (otpPepper.isBlank()) {
            throw new IllegalStateException("NEXDRIVE_OTP_PEPPER must be configured");
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    otpPepper.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            ));
            return HexFormat.of().formatHex(
                    mac.doFinal(code.getBytes(StandardCharsets.UTF_8))
            );
        } catch (Exception exception) {
            throw new IllegalStateException("Could not hash verification code", exception);
        }
    }

    private void validatePassword(String password) {
        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;

        if (byteLength < 8 || byteLength > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must be between 8 and 72 UTF-8 bytes"
            );
        }
    }

    private ResponseStatusException invalidCode() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "The verification code is incorrect or expired."
        );
    }
}
