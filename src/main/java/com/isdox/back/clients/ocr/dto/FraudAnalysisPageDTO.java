package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record FraudAnalysisPageDTO(
    @JsonProperty("page_number") Integer pageNumber,
    @JsonProperty("image_base64") String imageBase64,
    @JsonProperty("stamps") List<DetectionItemDTO> stamps,
    @JsonProperty("signatures") List<DetectionItemDTO> signatures,
    @JsonProperty("doc_type") String docType,
    @JsonProperty("nomenclator_id") String nomenclatorId
) {}
