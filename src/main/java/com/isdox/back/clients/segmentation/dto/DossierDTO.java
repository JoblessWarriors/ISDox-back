package com.isdox.back.clients.segmentation.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DossierDTO(
        @JsonProperty("dossier_index") Integer dossierIndex,
        @JsonProperty("request_page") Integer requestPage,
        @JsonProperty("request_doc_type") String requestDocType,
        @JsonProperty("department") String department,
        @JsonProperty("retention") String retention,
        @JsonProperty("attachment_pages") List<Integer> attachmentPages,
        @JsonProperty("attachment_doc_types") List<String> attachmentDocTypes
) {}
