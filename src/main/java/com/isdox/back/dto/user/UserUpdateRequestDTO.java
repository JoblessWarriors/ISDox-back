package com.isdox.back.dto.user;

import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

@Schema(description = "Data Transfer Object for updating an existing User")
public record UserUpdateRequestDTO(
        @Email(message = "Invalid email format")
        @Schema(description = "User's email address", example = "john.doe@example.com")
        String email,

        @Pattern(regexp = ".*\\S.*", message = "First name must not be blank if provided")
        @Size(max = 100)
        @Schema(description = "User's first name", example = "John")
        String firstName,

        @Pattern(regexp = ".*\\S.*", message = "Last name must not be blank if provided")
        @Size(max = 100)
        @Schema(description = "User's last name", example = "Doe")
        String lastName,

        @Schema(description = "Type of identity document", example = "CI")
        IdentityType identityType,

        @Pattern(regexp = ".*\\S.*", message = "Identity number must not be blank if provided")
        @Schema(description = "Identity document number", example = "1234567890123")
        String identityNumber,

        @Schema(description = "Set of roles assigned to the user (Requires admin privileges)")
        Set<UserRole> roles,
        
        @Schema(description = "Set of department IDs the user belongs to (Requires admin privileges)")
        Set<UUID> departmentIds
) {
}

