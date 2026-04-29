package com.isdox.back.dto.registry;

import com.isdox.back.dto.user.UserResponseDTO;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Data Transfer Object containing Registry Entry details")
public record RegistryEntryResponseDTO(
        @Schema(description = "Registry Entry ID", example = "123e4567-e89b-12d3-a456-426614174000")
        UUID id,

        @Schema(description = "Registration number", example = "1001")
        Long registrationNumber,

        @Schema(description = "Registration year", example = "2024")
        Integer registrationYear,

        @Schema(description = "Date of registration", example = "2024-03-15")
        LocalDate registrationDate,

        @Schema(description = "External document number, if applicable", example = "EXT-12345")
        String externalDocNumber,

        @Schema(description = "Sender of the document", example = "John Doe")
        String sender,

        @Schema(description = "Summary of the document", example = "Request for permit")
        String summary,

        @Schema(description = "Date of dispatch, if applicable", example = "2024-03-16")
        LocalDate dispatchDate,

        @Schema(description = "Recipient of the document", example = "City Council")
        String recipient,

        @Schema(description = "Linked registration number, if applicable", example = "1000")
        Long linkedRegistrationNumber,

        @Schema(description = "User who registered the entry")
        UserResponseDTO registeredBy
) {
}

