package com.isdox.back.dto.document;

import com.isdox.back.clients.extraction.dto.ExtractedMetadataFieldDTO;
import java.util.List;

public record DocumentProcessingResult(
        String fullText,
        Integer pageCount,
        String documentType,
        String documentRole,
        String department,
        List<ExtractedMetadataFieldDTO> extractedFields,
        Boolean hasStamp,
        Boolean hasSignature,
        Integer stampCount,
        Integer signatureCount,
        Boolean isCi,
        String ciType,
        Float ciConfidence
) {}
