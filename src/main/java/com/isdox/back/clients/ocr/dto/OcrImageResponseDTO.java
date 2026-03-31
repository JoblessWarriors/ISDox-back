package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public record OcrImageResponseDTO(
        String text,
        List<OcrBoundingBoxDTO> boxes,
        Map<String, Object> metadata,
        @JsonProperty("processing_time_ms") Double processingTimeMs
) {}