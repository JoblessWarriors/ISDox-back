package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record CiClassificationDTO(
        @JsonProperty("is_ci") Boolean isCi,
        @JsonProperty("ci_type") String ciType,
        @JsonProperty("confidence") Float confidence,
        @JsonProperty("signals") List<String> signals,
        @JsonProperty("latency_ms") Float latencyMs,
        @JsonProperty("error") String error
) {}
