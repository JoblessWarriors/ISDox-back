package com.isdox.back.clients.segmentation.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SegmentationResponseDTO(
        @JsonProperty("filename") String filename,
        @JsonProperty("total_pages") Integer totalPages,
        @JsonProperty("classified_pages") List<ClassifiedPageDTO> classifiedPages,
        @JsonProperty("dossiers") List<DossierDTO> dossiers,
        @JsonProperty("processing_time_ms") Float processingTimeMs
) {}
