package com.isdox.back.clients.extraction.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record ExtractedFieldDTO(
        String value,
        @JsonProperty("normalized_name")
        String normalizedName,
        @JsonProperty("display_label")
        String displayLabel,
        @JsonProperty("box_indices")
        List<Integer> boxIndices,
        List<List<List<Float>>> bboxes,
        Float confidence,
        boolean filled
) {}
