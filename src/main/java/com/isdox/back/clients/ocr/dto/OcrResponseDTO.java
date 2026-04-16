package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record OcrResponseDTO(
        String text,
        List<OcrBoundingBoxDTO> boxes,
        OcrMetadataDTO metadata,
        @JsonProperty("processing_time_ms") Double processingTimeMs
) {}
