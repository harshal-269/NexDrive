
package com.hdev.Storage_Service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "storage.r2")
public record R2Properties(
        String endpoint,
        String region,
        String bucket,
        String accessKey,
        String secretKey
) {}
