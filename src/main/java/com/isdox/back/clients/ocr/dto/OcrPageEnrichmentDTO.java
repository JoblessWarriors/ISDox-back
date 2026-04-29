package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OcrPageEnrichmentDTO(
        @JsonProperty("page_number") Integer pageNumber,
        @JsonProperty("sensitive_elements") SensitiveElementsDTO sensitiveElements,
        @JsonProperty("ci_classification") CiClassificationDTO ciClassification
) {}
