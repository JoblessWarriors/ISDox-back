package com.isdox.back.service;

import com.isdox.back.dto.document.DocumentProcessingResult;
import com.isdox.back.clients.segmentation.dto.SegmentationResponseDTO;
import com.isdox.back.clients.extraction.dto.MetadataExtractionResponseDTO;
import com.isdox.back.clients.ocr.dto.OcrResponseDTO;
import com.isdox.back.clients.segmentation.SegmentationServiceClient;
import com.isdox.back.clients.extraction.ExtractionServiceClient;
import com.isdox.back.clients.ocr.OcrServiceClient;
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
    private final SegmentationServiceClient segmentationServiceClient;

    public DocumentProcessingResult processDocumentAndExtractData(MultipartFile file) {
        String filename = file.getOriginalFilename();
        log.info("Orchestrating AI processing for file: {}", filename);

        log.info("Executing OCR processing");
        OcrResponseDTO ocrResponse = ocrServiceClient.performOcr(file);

        String fullText = ocrResponse.text();
        Integer pageCount = ocrResponse.metadata() != null ? ocrResponse.metadata().totalPages() : 1;

        log.info("Executing Segmentation");
        SegmentationResponseDTO segmentation = segmentationServiceClient.segmentDocument(ocrResponse);

        log.info("Executing Metadata Extraction");
        MetadataExtractionResponseDTO extractionResponse = extractionServiceClient.extractMetadata(ocrResponse);

        boolean hasStamp = false;
        boolean hasSignature = false;
        int stampCount = 0;
        int signatureCount = 0;
        boolean isCi = false;
        String ciType = "none";
        float maxCiConfidence = 0.0f;

        if (ocrResponse.metadata() != null && ocrResponse.metadata().pages() != null) {
            for (var page : ocrResponse.metadata().pages()) {
                if (page.sensitiveElements() != null) {
                    boolean pageHasStampFlag = Boolean.TRUE.equals(page.sensitiveElements().hasStamp());
                    int pageStampCount = page.sensitiveElements().stampCount() != null ? page.sensitiveElements().stampCount() : 0;
                    int pageStampsSize = page.sensitiveElements().stamps() != null ? page.sensitiveElements().stamps().size() : 0;

                    boolean pageHasSignatureFlag = Boolean.TRUE.equals(page.sensitiveElements().hasSignature());
                    int pageSignatureCount = page.sensitiveElements().signatureCount() != null ? page.sensitiveElements().signatureCount() : 0;
                    int pageSignaturesSize = page.sensitiveElements().signatures() != null ? page.sensitiveElements().signatures().size() : 0;

                    hasStamp = hasStamp || pageHasStampFlag || pageStampCount > 0 || pageStampsSize > 0;
                    hasSignature = hasSignature || pageHasSignatureFlag || pageSignatureCount > 0 || pageSignaturesSize > 0;

                    stampCount += Math.max(pageStampCount, pageStampsSize);
                    signatureCount += Math.max(pageSignatureCount, pageSignaturesSize);
                }
                if (page.ciClassification() != null) {
                    if (Boolean.TRUE.equals(page.ciClassification().isCi()) && page.ciClassification().confidence() != null && page.ciClassification().confidence() > maxCiConfidence) {
                        isCi = true;
                        maxCiConfidence = page.ciClassification().confidence();
                        ciType = page.ciClassification().ciType();
                    }
                }
            }
        }

        String finalDocumentType = null;
        String finalDocumentRole = null;
        String finalDepartment = null;

        if (segmentation != null && segmentation.classifiedPages() != null && !segmentation.classifiedPages().isEmpty()) {
            var firstPage = segmentation.classifiedPages().getFirst();
            finalDocumentType = firstPage.docSubtype() != null && !firstPage.docSubtype().isBlank() ?
                    firstPage.docSubtype() : firstPage.docType();
            finalDocumentRole = firstPage.role();
        }

        if (segmentation != null && segmentation.dossiers() != null && !segmentation.dossiers().isEmpty()) {
            finalDepartment = segmentation.dossiers().getFirst().department();
        }

        if (isCi && maxCiConfidence > 0.8f) {
            finalDocumentType = ciType;
            log.info("Overriding document type to {} based on CI classifier confidence: {}", ciType, maxCiConfidence);
        }

        return new DocumentProcessingResult(
                fullText,
                pageCount,
                finalDocumentType,
                finalDocumentRole,
                finalDepartment,
                extractionResponse != null ? extractionResponse.fields() : Collections.emptyList(),
                hasStamp,
                hasSignature,
                stampCount,
                signatureCount,
                isCi,
                ciType,
                maxCiConfidence
        );
    }
}
