
package com.hdev.Drive_Service.service;

import com.hdev.Drive_Service.model.User;

public record RefreshTokenRotation(
        User user,
        String rawToken
) {
}
