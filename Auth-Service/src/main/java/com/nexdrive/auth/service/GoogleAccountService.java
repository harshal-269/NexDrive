
package com.nexdrive.auth.service;

import com.nexdrive.auth.model.User;
import com.nexdrive.auth.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;

@Service
public class GoogleAccountService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    public GoogleAccountService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User findOrCreate(Map<String, Object> attributes) {

        String googleSubject = (String) attributes.get("sub");
        String email = (String) attributes.get("email");
        Object verified = attributes.get("email_verified");

        boolean emailVerified = Boolean.TRUE.equals(verified)
                || "true".equalsIgnoreCase(String.valueOf(verified));

        if (googleSubject == null || googleSubject.isBlank()
                || email == null || email.isBlank()
                || !emailVerified) {
            throw new IllegalArgumentException(
                    "Google account must provide a verified email and subject"
            );
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByGoogleSubject(googleSubject)
                .orElse(null);

        if (user != null) {
            return user;
        }

        user = userRepository.findByEmail(email).orElse(null);

        if (user != null) {
            if (user.getGoogleSubject() != null) {
                throw new IllegalArgumentException(
                        "This email is already linked to another Google account"
                );
            }

            user.setGoogleSubject(googleSubject);
            return user;
        }

        byte[] randomPassword = new byte[32];
        secureRandom.nextBytes(randomPassword);

        String unusablePassword = Base64.getEncoder()
                .encodeToString(randomPassword);

        User newUser = new User(
                email,
                passwordEncoder.encode(unusablePassword)
        );

        newUser.setGoogleSubject(googleSubject);

        return userRepository.save(newUser);
    }
}
