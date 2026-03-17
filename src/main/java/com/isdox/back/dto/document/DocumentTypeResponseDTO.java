package com.isdox.back.dto.document;

import com.isdox.back.dto.department.DepartmentResponseDTO;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Set;
import java.util.UUID;

@Schema(description = "Data Transfer Object containing Document Type details")
public record DocumentTypeResponseDTO(
        @Schema(description = "Document Type ID", example = "123e4567-e89b-12d3-a456-426614174000")
        UUID id,

        @Schema(description = "Name of the document type", example = "REQUEST")
        String name,

        @Schema(description = "Number of years to retain the document", example = "5")
        Integer retentionYears,

        @Schema(description = "Default department for this document type")
        DepartmentResponseDTO defaultDepartment,

        @Schema(description = "Set of required attachment types")
        Set<String> requiredAttachmentTypes
) {
}

