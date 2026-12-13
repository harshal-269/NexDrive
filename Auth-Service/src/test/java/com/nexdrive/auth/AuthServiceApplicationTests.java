package com.nexdrive.auth;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class AuthServiceApplicationTests {

    private static final TestKeys TEST_KEYS = generateTestKeys();

    @DynamicPropertySource
    static void registerIsolatedTestProperties(DynamicPropertyRegistry registry) {
        // Never let a context-load test connect to or modify the developer's
        // persistent Auth-Service H2 database.
        registry.add(
                "spring.datasource.url",
                () -> "jdbc:h2:mem:nexdrive-auth-test;DB_CLOSE_DELAY=-1"
        );
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.jpa.open-in-view", () -> "false");

        // Keep this test independent from a running Eureka server and local
        // deployment credentials.
        registry.add("eureka.client.enabled", () -> "false");
        registry.add("eureka.client.register-with-eureka", () -> "false");
        registry.add("eureka.client.fetch-registry", () -> "false");
        registry.add(
                "eureka.client.service-url.defaultZone",
                () -> "http://localhost:8761/eureka/"
        );

        registry.add("GOOGLE_CLIENT_ID", () -> "nexdrive-test-client");
        registry.add("GOOGLE_CLIENT_SECRET", () -> "nexdrive-test-secret");
        registry.add("EUREKA_USERNAME", () -> "test");
        registry.add("EUREKA_PASSWORD", () -> "test");
        registry.add("NEXDRIVE_MONITOR_USERNAME", () -> "test-monitor");
        registry.add("NEXDRIVE_MONITOR_PASSWORD", () -> "test-monitor-password");

        // Generate disposable RSA keys for the test context. Tests must not
        // depend on private deployment keys being present on the machine/CI.
        registry.add(
                "nexdrive.jwt.public-key-path",
                () -> TEST_KEYS.publicKey().toString()
        );
        registry.add(
                "nexdrive.jwt.private-key-path",
                () -> TEST_KEYS.privateKey().toString()
        );
    }

    @Test
    void contextLoads() {
        assertTrue(true);
    }

    private static TestKeys generateTestKeys() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();

            Path directory = Files.createTempDirectory("nexdrive-auth-test-keys-");
            Path publicKey = directory.resolve("auth-test-public.pem");
            Path privateKey = directory.resolve("auth-test-private.pem");

            Files.writeString(
                    publicKey,
                    toPem("PUBLIC KEY", pair.getPublic().getEncoded())
            );
            Files.writeString(
                    privateKey,
                    toPem("PRIVATE KEY", pair.getPrivate().getEncoded())
            );

            publicKey.toFile().deleteOnExit();
            privateKey.toFile().deleteOnExit();
            directory.toFile().deleteOnExit();

            return new TestKeys(publicKey, privateKey);
        } catch (Exception exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    private static String toPem(String type, byte[] encoded) {
        String body = Base64.getMimeEncoder(64, new byte[]{'\n'})
                .encodeToString(encoded);
        return "-----BEGIN " + type + "-----\n"
                + body
                + "\n-----END " + type + "-----\n";
    }

    private record TestKeys(Path publicKey, Path privateKey) {
    }
}
