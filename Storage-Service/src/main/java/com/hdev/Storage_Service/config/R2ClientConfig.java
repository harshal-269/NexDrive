
package com.hdev.Storage_Service.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

import java.net.URI;

@Configuration
@ConditionalOnProperty(
        name = "storage.provider",
        havingValue = "r2"
)
public class R2ClientConfig {

    @Bean
    public S3Client s3Client(R2Properties properties) {

        if (properties.endpoint() == null
                || properties.endpoint().isBlank()
                || properties.region() == null
                || properties.region().isBlank()
                || properties.bucket() == null
                || properties.bucket().isBlank()
                || properties.accessKey() == null
                || properties.accessKey().isBlank()
                || properties.secretKey() == null
                || properties.secretKey().isBlank()) {

            throw new IllegalStateException(
                    "Cloudflare R2 configuration is incomplete"
            );
        }

        AwsBasicCredentials credentials = AwsBasicCredentials.create(
                properties.accessKey(),
                properties.secretKey()
        );

        return S3Client.builder()
                .endpointOverride(URI.create(properties.endpoint()))
                .region(Region.of(properties.region()))
                .credentialsProvider(
                        StaticCredentialsProvider.create(credentials)
                )
                .serviceConfiguration(
                        S3Configuration.builder()
                                .pathStyleAccessEnabled(true)
                                .chunkedEncodingEnabled(false)
                                .build()
                )
                .build();
    }
}
