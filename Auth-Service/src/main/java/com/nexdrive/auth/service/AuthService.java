
package com.nexdrive.auth.service;

import com.nexdrive.auth.dto.AuthResponse;
import com.nexdrive.auth.dto.LoginRequest;
import com.nexdrive.auth.dto.RegisterRequest;
import com.nexdrive.auth.model.User;
import com.nexdrive.auth.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final OAuthCodeService oauthCodeService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            OAuthCodeService oauthCodeService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.oauthCodeService = oauthCodeService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.email());
        String password = request.password();

        validatePassword(password);

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        User user = new User(
                email,
                passwordEncoder.encode(password)
        );

        userRepository.saveAndFlush(user);

        return createAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {

        String email = normalizeEmail(request.email());

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"
                ));

        if (!passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        return createAuthResponse(user);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse refresh(String rawToken) {

        RefreshTokenService.RefreshTokenRotation rotation =
                refreshTokenService.rotate(rawToken);

        return new AuthResponse(
                jwtService.generateAccessToken(rotation.user()),
                rotation.rawToken(),
                "Bearer",
                jwtService.getExpirationSeconds()
        );
    }

    @Transactional
    public void logout(String rawToken) {
        refreshTokenService.revoke(rawToken);
    }

    @Transactional
    public AuthResponse exchangeOAuthCode(String code) {

        User user = oauthCodeService.consume(code);

        return createAuthResponse(user);
    }

    private AuthResponse createAuthResponse(User user) {

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.create(user);

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getExpirationSeconds()
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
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
}
