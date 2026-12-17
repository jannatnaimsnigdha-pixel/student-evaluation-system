package com.campus.evaluation.dto;

import java.time.Instant;

public record AuthResponse(
        String token,
        Instant expiresAt,
        UserDto user
) {
}
