package com.isdox.back.dto.dossier;

import com.isdox.back.domain.enums.DossierStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "DTO for updating the status of a Dossier")
public record DossierStatusUpdateDTO(
        @Schema(description = "The new status to apply to the Dossier", example = "UNREGISTERED")
        @NotNull(message = "Status cannot be null")
        DossierStatus status
) {
}
