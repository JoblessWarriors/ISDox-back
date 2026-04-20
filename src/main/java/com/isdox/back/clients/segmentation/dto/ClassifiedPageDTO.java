package com.isdox.back.clients.segmentation.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ClassifiedPageDTO(
        @JsonProperty("page_number") Integer pageNumber,
        @JsonProperty("doc_type") String docType,
        @JsonProperty("doc_subtype") String docSubtype,
        @JsonProperty("doc_type_confidence") Float docTypeConfidence,
        @JsonProperty("doc_type_method") String docTypeMethod,
        @JsonProperty("nomenclator_id") String nomenclatorId,
        @JsonProperty("department") String department,
        @JsonProperty("department_confidence") Float departmentConfidence,
        @JsonProperty("retention") String retention,
        @JsonProperty("role") String role,
        @JsonProperty("is_boundary") Boolean isBoundary,
        @JsonProperty("boundary_signals") List<String> boundarySignals,
        @JsonProperty("raw_text_preview") String rawTextPreview
) {}
