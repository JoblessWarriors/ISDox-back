package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record OcrMetadataDTO(
        String filename,
        @JsonProperty("content_type") String contentType,
        Boolean preprocessed,
        @JsonProperty("num_boxes") Integer numBoxes,
        String lang,
        String source,
        @JsonProperty("document_type") String documentType,
        @JsonProperty("total_pages") Integer totalPages,
        List<OcrPageEnrichmentDTO> pages
) {
    public OcrMetadataDTO {
        if (pages == null) {
            pages = java.util.List.of();
        }
    }
}
