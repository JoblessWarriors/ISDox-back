package com.isdox.back.dto;

import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

@Schema(description = "Data Transfer Object for creating a new User")
public record UserCreateRequestDTO(
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Schema(description = "User's email address", example = "john.doe@example.com")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters long")
        @Schema(description = "User's password", example = "SecureP@ss123")
        String password,

        @NotBlank(message = "First name is required")
        @Size(max = 100)
        @Schema(description = "User's first name", example = "John")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100)
        @Schema(description = "User's last name", example = "Doe")
        String lastName,

        @NotNull(message = "Identity type is required")
        @Schema(description = "Type of identity document", example = "CI")
        IdentityType identityType,

        @NotBlank(message = "Identity number is required")
        @Schema(description = "Identity document number", example = "1234567890123")
        String identityNumber,

        @Schema(description = "Set of roles assigned to the user")
        Set<UserRole> roles,

        @Schema(description = "Set of department IDs the user belongs to")
        Set<UUID> departmentIds,

        @Schema(description = "Institution ID to assign the user to (required for SUPER_ADMIN only, otherwise inferred from the creator's context)")
        UUID institutionId
) {
}
