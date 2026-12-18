package com.hdev.Drive_Service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:drive-service-context-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "drive.storage.internal-token=test-only-storage-token",
        "nexdrive.monitor.username=test-monitor",
        "nexdrive.monitor.password=test-monitor-password",
        "eureka.client.enabled=false",
        "spring.boot.admin.client.enabled=false"
})
class DriveServiceApplicationTests {

    private static final String TEST_PUBLIC_KEY_PATH = createTestPublicKey();

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add(
                "nexdrive.jwt.public-key-path",
                () -> TEST_PUBLIC_KEY_PATH
        );
    }

    private static String createTestPublicKey() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair keyPair = generator.generateKeyPair();

            String encodedKey = Base64.getMimeEncoder(
                    64,
                    "\n".getBytes(StandardCharsets.US_ASCII)
            ).encodeToString(keyPair.getPublic().getEncoded());

            String pem = "-----BEGIN PUBLIC KEY-----\n"
                    + encodedKey
                    + "\n-----END PUBLIC KEY-----\n";

            Path keyFile = Files.createTempFile(
                    "nexdrive-drive-test-public-",
                    ".pem"
            );
            Files.writeString(keyFile, pem, StandardCharsets.US_ASCII);
            keyFile.toFile().deleteOnExit();

            return keyFile.toAbsolutePath().toString();
        } catch (NoSuchAlgorithmException | IOException exception) {
            throw new IllegalStateException(
                    "Unable to create an ephemeral RSA public key for tests",
                    exception
            );
        }
    }

    @Test
    void contextLoads() {
    }
}
