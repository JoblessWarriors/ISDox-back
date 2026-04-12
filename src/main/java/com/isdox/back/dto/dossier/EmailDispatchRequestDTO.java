package com.isdox.back.dto.dossier;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record EmailDispatchRequestDTO(
        @NotBlank
        @Email
        @Schema(description = "Recipient email address", example = "cetatean@email.com")
        String recipient,

        @NotBlank
        @Schema(description = "Email subject", example = "Raspuns Dosar")
        String subject,

        @NotBlank
        @Schema(description = "Email body", example = "Buna ziua...")
        String body
) {
}
