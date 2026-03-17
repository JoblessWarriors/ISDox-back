package com.isdox.back.dto.department;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Data Transfer Object for updating an existing Department")
public record DepartmentUpdateRequestDTO(
        @Pattern(regexp = ".*\\S.*", message = "Name must not be blank if provided")
        @Schema(description = "Department name", example = "Human Resources")
        String name,

        @Pattern(regexp = ".*\\S.*", message = "Code must not be blank if provided")
        @Size(max = 5, message = "Code cannot exceed 5 characters")
        @Schema(description = "Department code", example = "HR")
        String code,

        @Schema(description = "Department description", example = "Handles employee relations and payroll")
        String description
) {
}

