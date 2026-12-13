package com.hdev.Drive_Service.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.SecurityContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtConfigTest {

    private static final String EXPECTED_ISSUER = "nexdrive";
    private static final String EXPECTED_AUDIENCE = "nexdrive-drive";

    private static KeyPair trustedKeyPair;
    private static KeyPair untrustedKeyPair;
    private static JwtDecoder decoder;
    private static JwtEncoder trustedEncoder;
    private static JwtEncoder untrustedEncoder;

    @BeforeAll
    static void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);

        trustedKeyPair = generator.generateKeyPair();
        untrustedKeyPair = generator.generateKeyPair();

        JwtConfig config = new JwtConfig();
        decoder = config.jwtDecoder(
                (RSAPublicKey) trustedKeyPair.getPublic(),
                EXPECTED_ISSUER,
                EXPECTED_AUDIENCE
        );

        trustedEncoder = encoder(trustedKeyPair);
        untrustedEncoder = encoder(untrustedKeyPair);
    }

    @Test
    void acceptsTokenWithTrustedSignatureIssuerAndAudience() {
        String token = token(
                trustedEncoder,
                EXPECTED_ISSUER,
                List.of(EXPECTED_AUDIENCE),
                Instant.now().plusSeconds(300)
        );

        assertDoesNotThrow(() -> decoder.decode(token));
    }

    @Test
    void rejectsTokenWithWrongAudience() {
        String token = token(
                trustedEncoder,
                EXPECTED_ISSUER,
                List.of("another-service"),
                Instant.now().plusSeconds(300)
        );

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void rejectsTokenWithoutAudience() {
        String token = token(
                trustedEncoder,
                EXPECTED_ISSUER,
                List.of(),
                Instant.now().plusSeconds(300)
        );

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void rejectsTokenWithWrongIssuer() {
        String token = token(
                trustedEncoder,
                "untrusted-issuer",
                List.of(EXPECTED_AUDIENCE),
                Instant.now().plusSeconds(300)
        );

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void rejectsExpiredToken() {
        String token = token(
                trustedEncoder,
                EXPECTED_ISSUER,
                List.of(EXPECTED_AUDIENCE),
                Instant.now().minusSeconds(120)
        );

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void rejectsTokenSignedByUntrustedKey() {
        String token = token(
                untrustedEncoder,
                EXPECTED_ISSUER,
                List.of(EXPECTED_AUDIENCE),
                Instant.now().plusSeconds(300)
        );

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    private static JwtEncoder encoder(KeyPair keyPair) {
        RSAKey rsaJwk = new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                .privateKey(keyPair.getPrivate())
                .keyID("nexdrive-test-key")
                .build();

        return new NimbusJwtEncoder(
                new ImmutableJWKSet<SecurityContext>(new JWKSet(rsaJwk))
        );
    }

    private static String token(
            JwtEncoder encoder,
            String issuer,
            List<String> audience,
            Instant expiresAt
    ) {
        Instant now = Instant.now();
        // JWT builders require exp to be after iat, even when creating an
        // intentionally expired token for decoder validation tests.
        Instant issuedAt = expiresAt.isBefore(now)
                ? expiresAt.minusSeconds(300)
                : now;

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("d6b6a5a2-67f1-4f10-ae4e-3b4bdf4f8c1a")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .audience(audience)
                .build();

        return encoder.encode(
                JwtEncoderParameters.from(
                        JwsHeader.with(SignatureAlgorithm.RS256).build(),
                        claims
                )
        ).getTokenValue();
    }
}
