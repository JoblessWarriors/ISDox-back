package com.isdox.back.clients.llm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LlmRagResultDTO {
    @JsonProperty("document_id")
    private String documentId;
    @JsonProperty("chunk_index")
    private Integer chunkIndex;
    private Double score;
    private String preview;
    private Map<String, Object> metadata;
}
