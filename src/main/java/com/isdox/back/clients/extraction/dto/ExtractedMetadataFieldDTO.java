package com.isdox.back.clients.extraction.dto;

import java.util.List;

public record ExtractedMetadataFieldDTO(
        String key,
        String value,
        List<List<Integer>> bbox
) {}
