package com.isdox.back.clients.llm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RagIngestRequestDTO {
    @JsonProperty("institute_id")
    private UUID instituteId;
    @JsonProperty("document_id")
    private String documentId;
    @JsonProperty("text")
    private String text;
    @JsonProperty("lang")
    private String lang;
    @JsonProperty("extracted_fields")
    private Map<String, String> extractedFields;
    @JsonProperty("doc_type")
    private String docType;
    @JsonProperty("doc_role")
    private String docRole;
    @JsonProperty("department")
    private String department;
    @JsonProperty("retention")
    private String retention;
    @JsonProperty("nomenclator_id")
    private String nomenclatorId;
    @JsonProperty("dossier_id")
    private String dossierId;
    @JsonProperty("fraud_risk_level")
    private String fraudRiskLevel;
    @JsonProperty("fraud_risk_score")
    private Float fraudRiskScore;
    @JsonProperty("fraud_total_findings")
    private Integer fraudTotalFindings;
}
