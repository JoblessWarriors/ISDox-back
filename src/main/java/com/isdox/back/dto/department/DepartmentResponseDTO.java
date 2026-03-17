package com.isdox.back.dto.department;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Data Transfer Object containing Department details")
public record DepartmentResponseDTO(
        @Schema(description = "Department ID", example = "123e4567-e89b-12d3-a456-426614174000")
        UUID id,

        @Schema(description = "Department name", example = "Human Resources")
        String name,

        @Schema(description = "Department code", example = "HR")
        String code,

        @Schema(description = "Department description", example = "Handles employee relations and payroll")
        String description
) {
}

