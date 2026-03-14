package com.isdox.back.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Data Transfer Object for updating an existing Department")
public record DepartmentUpdateRequestDTO(
        @Schema(description = "Department name", example = "Human Resources")
        String name,

        @Size(max = 5, message = "Code cannot exceed 5 characters")
        @Schema(description = "Department code", example = "HR")
        String code,

        @Schema(description = "Department description", example = "Handles employee relations and payroll")
        String description
) {
}
