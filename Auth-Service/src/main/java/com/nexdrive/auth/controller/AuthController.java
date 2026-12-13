package com.nexdrive.auth.controller;

import com.nexdrive.auth.dto.AuthResponse;
import com.nexdrive.auth.dto.LoginRequest;
import com.nexdrive.auth.dto.OAuthExchangeRequest;
import com.nexdrive.auth.dto.RefreshTokenRequest;
import com.nexdrive.auth.dto.RegisterRequest;
import com.nexdrive.auth.dto.ResendEmailOtpRequest;
import com.nexdrive.auth.dto.VerifyEmailOtpRequest;
import com.nexdrive.auth.service.AuthService;
import com.nexdrive.auth.service.EmailRegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final EmailRegistrationService emailRegistrationService;

    public AuthController(
            AuthService authService,
            EmailRegistrationService emailRegistrationService
    ) {
        this.authService = authService;
        this.emailRegistrationService = emailRegistrationService;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        emailRegistrationService.startRegistration(request);
        return ResponseEntity.accepted().body(Map.of(
                "message",
                "If this address can be registered, a verification code will be sent."
        ));
    }

    @PostMapping("/register/verify")
    public ResponseEntity<AuthResponse> verifyRegistration(
            @Valid @RequestBody VerifyEmailOtpRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(emailRegistrationService.verifyRegistration(request));
    }

    @PostMapping("/register/resend")
    public ResponseEntity<Map<String, String>> resendRegistrationCode(
            @Valid @RequestBody ResendEmailOtpRequest request
    ) {
        emailRegistrationService.resendCode(request.email());
        return ResponseEntity.accepted().body(Map.of(
                "message",
                "If a pending verification exists, a new code will be sent when eligible."
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @Valid @RequestBody RefreshTokenRequest request
    ) {
        authService.logout(request.refreshToken());
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @PostMapping("/oauth/exchange")
    public ResponseEntity<AuthResponse> exchangeOAuthCode(
            @Valid @RequestBody OAuthExchangeRequest request
    ) {
        return ResponseEntity.ok(authService.exchangeOAuthCode(request.code()));
    }
}
