package com.isdox.back.dto.dossier;

import com.isdox.back.domain.enums.DossierStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record BulkDossierStatusUpdateDTO(
        @Schema(description = "List of Dossier IDs to update", example = "[\"123e4567-e89b-12d3-a456-426614174000\", \"123e4567-e89b-12d3-a456-426614174001\"]")
        @NotEmpty(message = "Dossier IDs list cannot be empty")
        List<UUID> dossierIds,

        @Schema(description = "The new status to apply", example = "ARCHIVED")
        @NotNull(message = "Status is required")
        DossierStatus status
) {
}
