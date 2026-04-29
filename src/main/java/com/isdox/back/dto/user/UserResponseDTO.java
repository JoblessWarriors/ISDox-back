package com.isdox.back.dto.user;

import com.isdox.back.dto.department.DepartmentResponseDTO;

import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Schema(description = "Data Transfer Object containing User details")
public record UserResponseDTO(
        @Schema(description = "User ID", example = "123e4567-e89b-12d3-a456-426614174000")
        UUID id,

        @Schema(description = "User's email address", example = "john.doe@example.com")
        String email,

        @Schema(description = "User's first name", example = "John")
        String firstName,

        @Schema(description = "User's last name", example = "Doe")
        String lastName,

        @Schema(description = "User's profile image URL", example = "https://storage.example.com/avatar.jpg")
        String profileImageUrl,

        @Schema(description = "Type of identity document", example = "ID_CARD")
        IdentityType identityType,

        @Schema(description = "Identity document number", example = "AB123456")
        String identityNumber,

        @Schema(description = "Set of roles assigned to the user")
        Set<UserRole> roles,

        @Schema(description = "Set of departments the user belongs to")
        Set<DepartmentResponseDTO> departments,

        @Schema(description = "Whether the user account is active", example = "true")
        boolean isActive,

        @Schema(description = "ID of the institution the user belongs to")
        UUID institutionId,

        @Schema(description = "ID of the user who created this account")
        UUID createdBy,

        @Schema(description = "Timestamp when the account was created")
        Instant createdAt
) {
}

