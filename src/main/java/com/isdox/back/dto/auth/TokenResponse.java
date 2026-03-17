package com.isdox.back.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;

public record TokenResponse(
    @Schema(description = "JWT Bearer token for authentication", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
    String token,
    @Schema(description = "Token expiration time in milliseconds", example = "86400000")
    long expiresIn
) {}

