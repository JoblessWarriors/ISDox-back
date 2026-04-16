package com.isdox.back.clients.ocr.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record DetectionItemDTO(
        @JsonProperty("class_id") Integer classId,
        @JsonProperty("class_name") String className,
        @JsonProperty("confidence") Float confidence,
        @JsonProperty("bbox") List<Float> bbox,
        @JsonProperty("bbox_norm") List<Float> bboxNorm,
        @JsonProperty("image_extracted") String imageExtracted
) {}
