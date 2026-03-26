package com.isdox.back.clients.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record OcrEmbeddedImageDTO(
        @JsonProperty("page_number") Integer pageNumber,
        @JsonProperty("image_bytes") String imageBytes,
        List<Double> bbox,
        Integer width,
        Integer height,
        String label
) {}