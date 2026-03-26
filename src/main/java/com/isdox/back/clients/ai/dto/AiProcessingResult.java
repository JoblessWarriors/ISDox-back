package com.isdox.back.clients.ai.dto;

import java.util.List;
import java.util.Map;

public record AiProcessingResult(
        String fullText,
        Integer pageCount,
        String documentType,
        String documentRole,
        Map<String, Object> metadata,
        List<OcrBoundingBoxDTO> predefinedTextBoxes,
        List<OcrBoundingBoxDTO> citizenTextBoxes
) {}