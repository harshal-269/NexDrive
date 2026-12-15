package com.nexdrive.auth.service;

import com.nexdrive.auth.model.PasswordResetCode;
import com.nexdrive.auth.model.RefreshToken;
import com.nexdrive.auth.model.User;
import com.nexdrive.auth.repository.PasswordResetCodeRepository;
import com.nexdrive.auth.repository.RefreshTokenRepository;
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
public class PasswordResetService {
    private static final Duration CODE_LIFETIME = Duration.ofMinutes(5);
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    private static final int MAX_ATTEMPTS = 5;
    private final PasswordResetCodeRepository resetRepository;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailDeliveryService emailDeliveryService;
    private final String otpPepper;
    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetService(PasswordResetCodeRepository resetRepository,
            UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder, EmailDeliveryService emailDeliveryService,
            @Value("${nexdrive.email.otp-pepper:}") String otpPepper) {
        this.resetRepository = resetRepository;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailDeliveryService = emailDeliveryService;
        this.otpPepper = otpPepper;
    }

    @Transactional
    public void requestReset(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        if (userRepository.findByEmail(email).isEmpty()) return;

        Instant now = Instant.now();
        PasswordResetCode pending =
                resetRepository.findByEmail(email).orElse(null);
        if (pending != null && now.isBefore(pending.getResendAvailableAt())) return;

        String code = generateCode();
        if (pending == null) {
            pending = new PasswordResetCode(email, hashCode(code),
                    now.plus(CODE_LIFETIME), now.plus(RESEND_COOLDOWN));
        } else {
            pending.replace(hashCode(code), now.plus(CODE_LIFETIME),
                    now.plus(RESEND_COOLDOWN));
        }
        resetRepository.saveAndFlush(pending);
        emailDeliveryService.sendPasswordResetCode(email, code);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void confirmReset(String rawEmail, String otp, String newPassword) {
        String email = normalizeEmail(rawEmail);
        validatePassword(newPassword);
        PasswordResetCode pending =
                resetRepository.findByEmail(email)
                        .orElseThrow(this::invalidCode);

        Instant now = Instant.now();
        if (!now.isBefore(pending.getExpiresAt())) {
            resetRepository.delete(pending);
            throw invalidCode();
        }
        if (pending.getAttempts() >= MAX_ATTEMPTS) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many incorrect verification attempts. Request a new code.");
        }

        String suppliedHash = hashCode(otp);
        boolean matches = MessageDigest.isEqual(
                suppliedHash.getBytes(StandardCharsets.US_ASCII),
                pending.getCodeHash().getBytes(StandardCharsets.US_ASCII));
        if (!matches) {
            pending.recordFailedAttempt();
            throw invalidCode();
        }

        User user = userRepository.findByEmail(email).orElseThrow(this::invalidCode);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        resetRepository.delete(pending);

        for (RefreshToken token : refreshTokenRepository.findAllByUserId(user.getId())) {
            if (!token.isRevoked()) token.revoke(null);
        }
    }

    private String generateCode() { return "%06d".formatted(secureRandom.nextInt(1_000_000)); }
    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }

    private void validatePassword(String password) {
        int bytes = password.getBytes(StandardCharsets.UTF_8).length;
        if (bytes < 8 || bytes > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must be between 8 and 72 UTF-8 bytes");
        }
    }

    private String hashCode(String code) {
        if (otpPepper.isBlank()) throw new IllegalStateException("NEXDRIVE_OTP_PEPPER must be configured");
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(otpPepper.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(code.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Could not hash password reset code", exception);
        }
    }

    private ResponseStatusException invalidCode() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "The verification code is incorrect or expired.");
    }
}
