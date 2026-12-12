
package com.hdev.Drive_Service.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageClientConfig {

    @Bean
    public RequestInterceptor storageAuthInterceptor(
            @Value("${drive.storage.internal-token}") String token
    ) {

        if (token == null || token.isBlank()) {
            throw new IllegalStateException(
                    "Storage internal token is not configured"
            );
        }

        return template ->
                template.header("X-Internal-Token", token);
    }
}
