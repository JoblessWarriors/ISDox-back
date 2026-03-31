package com.isdox.back.dto.document;

import com.isdox.back.domain.DocumentMetadataField;
import com.isdox.back.dto.user.UserResponseDTO;

import com.isdox.back.domain.enums.DocumentRole;
import com.isdox.back.domain.enums.FraudRiskLevel;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(description = "Data Transfer Object containing Document details")
public record DocumentResponseDTO(
        @Schema(description = "Document ID", example = "123e4567-e89b-12d3-a456-426614174000")
        UUID id,

        @Schema(description = "Role of the document in the dossier", example = "REQUEST")
        DocumentRole role,

        @Schema(description = "Document type details")
        DocumentTypeResponseDTO type,

        @Schema(description = "Original filename", example = "evidence.pdf")
        String originalFilename,

        @Schema(description = "Storage path in the file system or object storage", example = "dossiers/123/documents/456.pdf")
        String storagePath,

        @Schema(description = "Extracted text from the document")
        String extractedText,

        @Schema(description = "Whether the document has been indexed for search", example = "true")
        boolean isIndexedForSearch,

        @Schema(description = "Structured metadata associated with the document (key, value, bounding boxes)")
        List<DocumentMetadataField> metadata,

        @Schema(description = "Number of pages in the document", example = "5")
        Integer pageCount,

        @Schema(description = "Assessed fraud risk level", example = "LOW")
        FraudRiskLevel fraudRiskLevel,

        @Schema(description = "Fraud report details")
        String fraudReport,

        @Schema(description = "User who uploaded the document")
        UserResponseDTO uploader
) {
}

