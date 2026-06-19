package com.isdox.back.service;

import com.isdox.back.dto.document.DocumentProcessingResult;
import com.isdox.back.clients.segmentation.dto.SegmentationResponseDTO;
import com.isdox.back.clients.extraction.dto.ExtractionResponseDTO;
import com.isdox.back.clients.ocr.dto.OcrResponseDTO;
import com.isdox.back.clients.segmentation.SegmentationServiceClient;
import com.isdox.back.clients.extraction.ExtractionServiceClient;
import com.isdox.back.clients.ocr.OcrServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@Primary
@Slf4j
public class DocumentAnalyzerService {

    private final OcrServiceClient ocrServiceClient;
    private final ExtractionServiceClient extractionServiceClient;
    private final SegmentationServiceClient segmentationServiceClient;
    private final java.util.concurrent.Executor executor;

    public DocumentAnalyzerService(
            OcrServiceClient ocrServiceClient,
            ExtractionServiceClient extractionServiceClient,
            SegmentationServiceClient segmentationServiceClient,
            @org.springframework.beans.factory.annotation.Qualifier("taskExecutor") java.util.concurrent.Executor executor
    ) {
        this.ocrServiceClient = ocrServiceClient;
        this.extractionServiceClient = extractionServiceClient;
        this.segmentationServiceClient = segmentationServiceClient;
        this.executor = executor;
    }

    public DocumentProcessingResult processDocumentAndExtractData(MultipartFile file) {
        String filename = file.getOriginalFilename();
        log.info("Orchestrating AI processing for file: {}", filename);

        log.info("Executing OCR processing");
        OcrResponseDTO ocrResponse = ocrServiceClient.performOcr(file);

        String fullText = ocrResponse.text();
        Integer pageCount = ocrResponse.metadata() != null ? ocrResponse.metadata().totalPages() : 1;

        log.info("Executing Segmentation and Metadata Extraction in parallel on Virtual Threads");
        
        java.util.concurrent.CompletableFuture<SegmentationResponseDTO> segmentationFuture = 
                java.util.concurrent.CompletableFuture.supplyAsync(() -> segmentationServiceClient.segmentDocument(ocrResponse), executor);

        java.util.concurrent.CompletableFuture<ExtractionResponseDTO> extractionFuture = 
                java.util.concurrent.CompletableFuture.supplyAsync(() -> extractionServiceClient.extractMetadata(ocrResponse), executor);

        // Join parallel execution concurrently
        java.util.concurrent.CompletableFuture.allOf(segmentationFuture, extractionFuture).join();

        SegmentationResponseDTO segmentation = segmentationFuture.join();
        ExtractionResponseDTO extractionResponse = extractionFuture.join();

        log.info("Executing Fraud Detection");
        com.isdox.back.clients.ocr.dto.FraudAnalysisRequestDTO fraudRequest = buildFraudRequest(ocrResponse, extractionResponse, segmentation, filename);
        com.isdox.back.clients.ocr.dto.FraudAnalysisResponseDTO fraudResponse = null;
        try {
            fraudResponse = ocrServiceClient.performFraudAnalysis(fraudRequest);
        } catch (Exception e) {
            log.error("Fraud detection failed for document: {}", filename, e);
        }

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
                extractionResponse,
                hasStamp,
                hasSignature,
                stampCount,
                signatureCount,
                isCi,
                ciType,
                maxCiConfidence,
                fraudResponse != null ? fraudResponse.riskLevel() : "NOT_ANALYZED",
                fraudResponse != null ? fraudResponse.riskScore() : 0.0f,
                fraudResponse != null ? fraudResponse.totalFindings() : 0
        );
    }

    private com.isdox.back.clients.ocr.dto.FraudAnalysisRequestDTO buildFraudRequest(
            OcrResponseDTO ocr,
            ExtractionResponseDTO extraction,
            SegmentationResponseDTO segmentation,
            String filename) {

        var metadata = ocr.metadata();
        var pages = metadata != null && metadata.pages() != null ? metadata.pages() : java.util.List.<com.isdox.back.clients.ocr.dto.OcrPageEnrichmentDTO>of();

        var classifiedMap = new java.util.HashMap<Integer, com.isdox.back.clients.segmentation.dto.ClassifiedPageDTO>();
        if (segmentation != null && segmentation.classifiedPages() != null) {
            for (var cp : segmentation.classifiedPages()) {
                classifiedMap.put(cp.pageNumber(), cp);
            }
        }

        var pagePayloads = new java.util.ArrayList<com.isdox.back.clients.ocr.dto.FraudAnalysisPageDTO>();
        for (var p : pages) {
            int pgNum = p.pageNumber() != null ? p.pageNumber() : 1;
            var cls = classifiedMap.getOrDefault(pgNum, null);
            var sens = p.sensitiveElements();

            pagePayloads.add(new com.isdox.back.clients.ocr.dto.FraudAnalysisPageDTO(
                    pgNum,
                    null, // imageBase64 not available
                    sens != null && sens.stamps() != null ? sens.stamps() : java.util.List.of(),
                    sens != null && sens.signatures() != null ? sens.signatures() : java.util.List.of(),
                    cls != null ? cls.docType() : "alte",
                    cls != null ? cls.nomenclatorId() : null
            ));
        }

        if (pagePayloads.isEmpty()) {
            var firstCls = (segmentation != null && segmentation.classifiedPages() != null && !segmentation.classifiedPages().isEmpty())
                    ? segmentation.classifiedPages().getFirst() : null;
            pagePayloads.add(new com.isdox.back.clients.ocr.dto.FraudAnalysisPageDTO(
                    1,
                    null,
                    java.util.List.of(),
                    java.util.List.of(),
                    firstCls != null ? firstCls.docType() : "alte",
                    firstCls != null ? firstCls.nomenclatorId() : null
            ));
        }

        var sf = extraction != null ? extraction.standardFields() : null;
        java.util.Map<String, String> extractedFields = new java.util.HashMap<>();
        if (sf != null) {
            putIfPresent(extractedFields, "document_date", sf.dataDocument());
            putIfPresent(extractedFields, "cnp", sf.cnp());
            putIfPresent(extractedFields, "serie_buletin", sf.serieBuletin());
            putIfPresent(extractedFields, "nr_buletin", sf.nrBuletin());
            putIfPresent(extractedFields, "nr_document", sf.nrDocument());
            putIfPresent(extractedFields, "nume_prenume", sf.numePrenume());
            putIfPresent(extractedFields, "judet", sf.judet());
            putIfPresent(extractedFields, "localitate", sf.localitate());
            putIfPresent(extractedFields, "cod_postal", sf.codPostal());
            putIfPresent(extractedFields, "cui", sf.cui());
            putIfPresent(extractedFields, "telefon", sf.telefon());
            putIfPresent(extractedFields, "email", sf.email());
            putIfPresent(extractedFields, "eliberat_de", sf.eliberatDe());
        }

        java.util.Map<String, String> pdfMetadata = new java.util.HashMap<>();
        // Note: pdf metadata fields like creationDate, modificationDate, etc. are currently not available in OcrMetadataDTO

        return new com.isdox.back.clients.ocr.dto.FraudAnalysisRequestDTO(
                filename,
                extractedFields.get("document_date"),
                pdfMetadata,
                extractedFields,
                pagePayloads
        );
    }

    private void putIfPresent(java.util.Map<String, String> map, String key, com.isdox.back.clients.extraction.dto.ExtractedFieldDTO field) {
        if (field != null && field.value() != null) {
            map.put(key, field.value());
        }
    }
}
