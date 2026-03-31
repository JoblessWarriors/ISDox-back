package com.isdox.back.dto.document;

import com.isdox.back.clients.extraction.dto.ExtractedMetadataFieldDTO;
import java.util.List;

public record DocumentProcessingResult(
        String fullText,
        Integer pageCount,
        String documentType,
        String documentRole,
        List<ExtractedMetadataFieldDTO> extractedFields
) {}
