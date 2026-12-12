
package com.hdev.Drive_Service.dto.auth;

import java.util.UUID;

public record AuthResponse(
        UUID userId,
        String email,
        String accessToken,
        String tokenType
) {
}
