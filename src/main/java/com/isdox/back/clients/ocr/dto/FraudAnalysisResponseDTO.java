package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record FraudAnalysisResponseDTO(
    @JsonProperty("risk_level") String riskLevel,
    @JsonProperty("risk_score") Float riskScore,
    @JsonProperty("total_findings") Integer totalFindings
) {}
