package com.isdox.back.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Data Transfer Object for changing a user's password")
public record UserChangePasswordRequestDTO(
        @NotBlank(message = "Old password is required")
        @Schema(description = "The user's current password", example = "OldP@ss123")
        String oldPassword,

        @NotBlank(message = "New password is required")
        @Size(min = 8, message = "New password must be at least 8 characters long")
        @Pattern(regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!_\\-\\[\\]{}|;:,.<>?]).*$", message = "New password must contain at least one digit, one lowercase, one uppercase, and one special character")
        @Schema(description = "The new password", example = "NewSecureP@ss123!")
        String newPassword,

        @NotBlank(message = "Confirmed password is required")
        @Schema(description = "Confirmation of the new password", example = "NewSecureP@ss123!")
        String confirmedPassword
) {
}

