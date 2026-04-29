package com.isdox.back.dto.department;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Data Transfer Object for creating a new Department")
public record DepartmentCreateRequestDTO(
        @NotBlank(message = "Name is required")
        @Schema(description = "Department name", example = "Human Resources")
        String name,

        @NotBlank(message = "Code is required")
        @Size(max = 5, message = "Code cannot exceed 5 characters")
        @Schema(description = "Department code", example = "HR")
        String code,

        @Schema(description = "Department description", example = "Handles employee relations and payroll")
        String description
) {
}

