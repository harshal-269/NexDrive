
package com.nexdrive.auth.service;

import com.nexdrive.auth.model.OAuthAuthorizationCode;
import com.nexdrive.auth.model.User;
import com.nexdrive.auth.repository.OAuthAuthorizationCodeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class OAuthCodeService {

    private final OAuthAuthorizationCodeRepository repository;
    private final SecureRandom secureRandom = new SecureRandom();

    public OAuthCodeService(OAuthAuthorizationCodeRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public String create(User user) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        String rawCode = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        repository.save(new OAuthAuthorizationCode(
                user,
                hash(rawCode),
                Instant.now().plusSeconds(60)
        ));

        return rawCode;
    }

    @Transactional
    public User consume(String rawCode) {

        OAuthAuthorizationCode code = repository
                .findByHash(hash(rawCode))
                .orElseThrow(() -> invalidCode());

        if (!code.isUsable()) {
            throw invalidCode();
        }

        Instant now = Instant.now();

        int updated = repository.markUsedIfAvailable(
                code.getCodeHash(),
                now,
                now
        );

        if (updated != 1) {
            throw invalidCode();
        }

        return code.getUser();
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);

        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private ResponseStatusException invalidCode() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid or expired authorization code"
        );
    }
}
