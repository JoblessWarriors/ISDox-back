package com.isdox.back.clients.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record BoundingBoxesResponseDTO(
        @JsonProperty("predefined_text") List<OcrBoundingBoxDTO> predefinedText,
        @JsonProperty("citizen_text") List<OcrBoundingBoxDTO> citizenText
) {}