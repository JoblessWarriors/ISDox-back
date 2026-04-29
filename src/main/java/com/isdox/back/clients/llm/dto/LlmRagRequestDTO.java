package com.isdox.back.clients.llm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LlmRagRequestDTO {
    @JsonProperty("query")
    private String query;
    @JsonProperty("institute_id")
    private UUID institutionId;
    @JsonProperty("top_k")
    @Builder.Default
    private Integer topK = 5;
    @JsonProperty("lang")
    @Builder.Default
    private String lang = "ro";
}
