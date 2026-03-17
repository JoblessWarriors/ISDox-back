package com.isdox.back.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record TokenRequest(
    @Schema(description = "User's email address", example = "userA@test.com")
    @Email(message = "Email must be valid")
    @NotBlank(message = "Email is required")
    String email,

    @Schema(description = "User's password", example = "securepassword123")
    @NotBlank(message = "Password is required")
    String password
) {}

