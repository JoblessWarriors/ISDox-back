
package com.isdox.back.clients.classification.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ClassificationResponseDTO(
        @JsonProperty("document_type") String documentType,
        @JsonProperty("document_role") String documentRole,
        Double confidence
) {}