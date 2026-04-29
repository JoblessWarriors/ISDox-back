package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public record FraudAnalysisRequestDTO(
    @JsonProperty("filename") String filename,
    @JsonProperty("document_date") String documentDate,
    @JsonProperty("pdf_metadata") Map<String, String> pdfMetadata,
    @JsonProperty("extracted_fields") Map<String, String> extractedFields,
    @JsonProperty("pages") List<FraudAnalysisPageDTO> pages
) {}
