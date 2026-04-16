package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record SensitiveElementsDTO(
        @JsonProperty("stamps") List<DetectionItemDTO> stamps,
        @JsonProperty("signatures") List<DetectionItemDTO> signatures,
        @JsonProperty("has_stamp") Boolean hasStamp,
        @JsonProperty("has_signature") Boolean hasSignature,
        @JsonProperty("stamp_count") Integer stampCount,
        @JsonProperty("signature_count") Integer signatureCount,
        @JsonProperty("detection_latency_ms") Float detectionLatencyMs,
        @JsonProperty("detection_error") String detectionError
) {}
