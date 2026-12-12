
package com.nexdrive.auth.util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

public class RsaKeyGenerator {

    public static void main(String[] args) throws Exception {

        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);

        KeyPair keyPair = generator.generateKeyPair();

        Path directory = Path.of("../secrets");
        Files.createDirectories(directory);

        String privateKey = """
                -----BEGIN PRIVATE KEY-----
                %s
                -----END PRIVATE KEY-----
                """.formatted(
                Base64.getMimeEncoder(64, new byte[]{'\n'})
                        .encodeToString(keyPair.getPrivate().getEncoded())
        );

        String publicKey = """
                -----BEGIN PUBLIC KEY-----
                %s
                -----END PUBLIC KEY-----
                """.formatted(
                Base64.getMimeEncoder(64, new byte[]{'\n'})
                        .encodeToString(keyPair.getPublic().getEncoded())
        );

        Files.writeString(directory.resolve("auth-private.pem"), privateKey);
        Files.writeString(directory.resolve("auth-public.pem"), publicKey);

        System.out.println("RSA key pair generated successfully!");
        System.out.println("Location: " + directory.toAbsolutePath());
    }
}
