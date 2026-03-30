package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record OcrPageDTO(
        @JsonProperty("page_number") Integer pageNumber,
        String text,
        Double confidence,
        String source,
        List<OcrBoundingBoxDTO> boxes,
        @JsonProperty("embedded_images") List<OcrEmbeddedImageDTO> embeddedImages,
        @JsonProperty("processing_time_ms") Double processingTimeMs
) {}