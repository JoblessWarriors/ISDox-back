package com.isdox.back.service;

import com.isdox.back.dto.document.DocumentProcessingResult;
import com.isdox.back.clients.classification.dto.ClassificationResponseDTO;
import com.isdox.back.clients.extraction.dto.MetadataExtractionRequestDTO;
import com.isdox.back.clients.extraction.dto.MetadataExtractionResponseDTO;
import com.isdox.back.clients.ocr.dto.OcrDocumentResponseDTO;
import com.isdox.back.clients.ocr.dto.OcrImageResponseDTO;
import com.isdox.back.clients.classification.ClassificationServiceClient;
import com.isdox.back.clients.extraction.ExtractionServiceClient;
import com.isdox.back.clients.ocr.OcrServiceClient;
import com.isdox.back.clients.ocr.config.OcrServiceConfig;
import com.isdox.back.util.FileUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;

@Service
@Primary
@RequiredArgsConstructor
@Slf4j
public class DocumentAnalyzerService {

    private final OcrServiceClient ocrServiceClient;
    private final ExtractionServiceClient extractionServiceClient;
    private final ClassificationServiceClient classificationServiceClient;

    private final OcrServiceConfig ocrConfig;

    public DocumentProcessingResult processDocumentAndExtractData(MultipartFile file) {
        String filename = file.getOriginalFilename();
        log.info("Orchestrating AI processing for file: {}", filename);

        String fullText;
        Integer pageCount;
        OcrImageResponseDTO imageOcr = null;
        OcrDocumentResponseDTO documentOcr = null;

        log.info("Executing OCR processing");
        if (isImage(filename)) {
            imageOcr = ocrServiceClient.performImageOcr(file);
            fullText = imageOcr.text();
            pageCount = 1;
        } else {
            documentOcr = ocrServiceClient.performDocumentOcr(file);
            fullText = documentOcr.fullText();
            pageCount = documentOcr.totalPages();
        }

        log.info("Executing Classification");
        ClassificationResponseDTO classification = classificationServiceClient.classifyDocument(file);

        log.info("Executing Metadata Extraction");
        MetadataExtractionRequestDTO extractionRequest = new MetadataExtractionRequestDTO(imageOcr, documentOcr);
        MetadataExtractionResponseDTO extractionResponse = extractionServiceClient.extractMetadata(extractionRequest); 

        return new DocumentProcessingResult(
                fullText,
                pageCount,
                classification != null ? classification.documentType() : null,
                classification != null ? classification.documentRole() : null,
                extractionResponse != null ? extractionResponse.fields() : Collections.emptyList()
        );
    }

    private boolean isImage(String filename) {
        String extension = FileUtil.getExtension(filename);
        return extension != null && ocrConfig.getImageExtensions() != null
                && ocrConfig.getImageExtensions().contains(extension);
    }
}
