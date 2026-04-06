package com.isdox.back.dto.registry;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@Schema(description = "Data Transfer Object for creating a Registry Entry")
public record RegistryEntryRequestDTO(
        @Schema(description = "The ID of the dossier to register", example = "123e4567-e89b-12d3-a456-426614174000")
        @NotNull(message = "Dossier ID is required")
        UUID dossierId,

        @Schema(description = "The ID of the department to route the dossier to", example = "123e4567-e89b-12d3-a456-426614174001")
        @NotNull(message = "Department ID is required")
        UUID departmentId
) {}
