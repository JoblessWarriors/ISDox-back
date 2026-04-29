package com.isdox.back.clients.llm.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LlmRagResponseDTO {
    @JsonProperty("text")
    private String text;
    @JsonProperty("referenced_dossier_ids")
    @JsonAlias("referencedDossierIds")
    private List<UUID> referencedDossierIds;
}
