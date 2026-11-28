package com.icms.auth.dto;

import java.time.LocalDateTime;

public record AuthResult(
        LoginResponse loginResponse,
        String refreshToken,
        LocalDateTime refreshTokenExpiresAt

) {
}