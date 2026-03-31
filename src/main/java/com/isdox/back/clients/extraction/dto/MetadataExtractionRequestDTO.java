package com.isdox.back.clients.extraction.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.isdox.back.clients.ocr.dto.OcrDocumentResponseDTO;
import com.isdox.back.clients.ocr.dto.OcrImageResponseDTO;

public record MetadataExtractionRequestDTO(
    @JsonProperty("image_ocr") OcrImageResponseDTO imageOcr,
    @JsonProperty("document_ocr") OcrDocumentResponseDTO documentOcr
) {}
