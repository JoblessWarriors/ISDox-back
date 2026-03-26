package com.isdox.back.clients.ai.dto;

import java.util.Map;

public record MetadataExtractionResponseDTO(
        Map<String, Object> data
) {}