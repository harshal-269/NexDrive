
package com.nexdrive.auth.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.SecurityContext;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Configuration
public class JwtConfig {

    @Bean
    public RSAKey rsaKey(
            @Value("${nexdrive.jwt.public-key-path}") String publicPath,
            @Value("${nexdrive.jwt.private-key-path}") String privatePath
    ) throws Exception {

        String publicPem = Files.readString(Path.of(publicPath));
        String privatePem = Files.readString(Path.of(privatePath));

        byte[] publicBytes = Base64.getMimeDecoder().decode(
                publicPem.replaceAll("-----[^-]+-----", "")
        );

        byte[] privateBytes = Base64.getMimeDecoder().decode(
                privatePem.replaceAll("-----[^-]+-----", "")
        );

        KeyFactory factory = KeyFactory.getInstance("RSA");

        RSAPublicKey publicKey = (RSAPublicKey) factory.generatePublic(
                new X509EncodedKeySpec(publicBytes)
        );

        RSAPrivateKey privateKey = (RSAPrivateKey) factory.generatePrivate(
                new PKCS8EncodedKeySpec(privateBytes)
        );

        return new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID("nexdrive-auth-key")
                .build();
    }

    @Bean
    public JwtEncoder jwtEncoder(RSAKey rsaKey) {

        JWKSet jwkSet = new JWKSet(rsaKey);

        return new NimbusJwtEncoder(
                new ImmutableJWKSet<SecurityContext>(jwkSet)
        );
    }
}
