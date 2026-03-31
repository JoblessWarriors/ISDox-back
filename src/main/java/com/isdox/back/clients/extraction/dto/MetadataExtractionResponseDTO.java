package com.isdox.back.clients.extraction.dto;

import java.util.List;

public record MetadataExtractionResponseDTO(
        List<ExtractedMetadataFieldDTO> fields
) {}
