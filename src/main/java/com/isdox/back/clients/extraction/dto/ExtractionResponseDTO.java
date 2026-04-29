package com.isdox.back.clients.extraction.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public record ExtractionResponseDTO(
        @JsonProperty("standard_fields")
        StandardFieldsDTO standardFields,

        @JsonProperty("other_important_information")
        Map<String, ExtractedFieldDTO> otherImportantInformation,

        @JsonProperty("empty_fields")
        List<String> emptyFields,

        String feedback,

        @JsonProperty("processing_time_ms")
        Float processingTimeMs
) {}
