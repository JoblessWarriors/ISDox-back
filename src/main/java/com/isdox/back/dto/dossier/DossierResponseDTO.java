package com.isdox.back.dto.dossier;

import com.isdox.back.dto.department.DepartmentResponseDTO;
import com.isdox.back.dto.document.DocumentResponseDTO;
import com.isdox.back.dto.registry.RegistryEntryResponseDTO;
import com.isdox.back.dto.user.UserResponseDTO;

import com.isdox.back.domain.enums.DossierStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Data Transfer Object containing Dossier details")
public record DossierResponseDTO(
        @Schema(description = "Dossier ID", example = "123e4567-e89b-12d3-a456-426614174000")
        UUID id,

        @Schema(description = "Current status of the dossier", example = "DRAFT")
        DossierStatus status,

        @Schema(description = "Department the dossier belongs to")
        DepartmentResponseDTO department,

        @Schema(description = "Specialist assigned to the dossier")
        UserResponseDTO assignedSpecialist,

        @Schema(description = "Registry entry associated with the dossier")
        RegistryEntryResponseDTO registryEntry,

        @Schema(description = "List of documents associated with the dossier")
        List<DocumentResponseDTO> documents,

        @Schema(description = "ID of the user who created the dossier")
        UUID createdBy,

        @Schema(description = "Timestamp when the dossier was created")
        Instant createdAt
) {
}

