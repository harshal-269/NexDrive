
package com.hdev.Drive_Service.dto;

public record StorageUsageResponse(
        long usedBytes,
        long quotaBytes,
        long availableBytes,
        double usagePercentage
) {
}
