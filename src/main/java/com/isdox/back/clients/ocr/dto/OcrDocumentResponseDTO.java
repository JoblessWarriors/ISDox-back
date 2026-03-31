package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public record OcrDocumentResponseDTO(
        String filename,
        @JsonProperty("file_type") String fileType,
        @JsonProperty("total_pages") Integer totalPages,
        List<OcrPageDTO> pages,
        @JsonProperty("full_text") String fullText,
        @JsonProperty("embedded_images") List<OcrEmbeddedImageDTO> embeddedImages,
        Map<String, Object> metadata,
        @JsonProperty("overall_confidence") Double overallConfidence,
        @JsonProperty("processing_time_ms") Double processingTimeMs
) {}