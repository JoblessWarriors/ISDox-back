package com.isdox.back.clients.ocr.dto;

import java.util.List;

public record OcrBoundingBoxDTO(
        String text,
        Double confidence,
        List<List<Integer>> bbox
) {}
