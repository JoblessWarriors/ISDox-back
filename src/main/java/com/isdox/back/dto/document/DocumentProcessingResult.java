package com.isdox.back.dto.document;

import com.isdox.back.clients.extraction.dto.ExtractionResponseDTO;

public record DocumentProcessingResult(
        String fullText,
        Integer pageCount,
        String documentType,
        String documentRole,
        String department,
        ExtractionResponseDTO extractionResponse,
        Boolean hasStamp,
        Boolean hasSignature,
        Integer stampCount,
        Integer signatureCount,
        Boolean isCi,
        String ciType,
        Float ciConfidence,
        String fraudRiskLevel,
        Float fraudRiskScore,
        Integer fraudTotalFindings
) {}

