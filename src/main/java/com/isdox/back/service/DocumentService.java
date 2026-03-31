package com.isdox.back.service;

import com.isdox.back.clients.extraction.dto.ExtractedMetadataFieldDTO;
import com.isdox.back.domain.*;
import com.isdox.back.domain.enums.DocumentRole;
import com.isdox.back.dto.document.DocumentProcessingResult;
import com.isdox.back.dto.document.DocumentResponseDTO;
import com.isdox.back.exception.UserNotFoundException;
import com.isdox.back.repository.DocumentRepository;
import com.isdox.back.repository.DocumentTypeRepository;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.service.validator.DocumentValidator;
import com.isdox.back.service.validator.DossierValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.isdox.back.converter.DocumentConverter.toDocumentResponseDTO;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private static final String ROLE_REQUEST = "REQUEST";
    private static final String STORAGE_PATH_FORMAT = "%s/%s-%s";

    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final DocumentTypeRepository documentTypeRepository;
    private final StorageService storageService;
    private final DocumentAnalyzerService documentAnalyzerService;
    private final DocumentValidator documentValidator;
    private final DossierValidator dossierValidator;

    @Transactional
    public DocumentResponseDTO uploadDocument(UUID dossierId, MultipartFile file, UUID uploaderId) {
        log.info("Starting document upload for dossier: {} by user: {}", dossierId, uploaderId);

        String originalFilename = documentValidator.validateAndGetFilename(file);
        documentValidator.validateExtension(originalFilename);

        Dossier dossier = dossierValidator.validateAndFetchDraft(dossierId);
        User uploader = fetchUploader(uploaderId);

        String storagePath = String.format(STORAGE_PATH_FORMAT, dossierId, UUID.randomUUID(), originalFilename);
        storageService.uploadDocument(storagePath, file);

        try {
            DocumentProcessingResult aiResult = documentAnalyzerService.processDocumentAndExtractData(file);

            Document document = buildDocument(dossier, uploader, originalFilename, storagePath, aiResult);

            Document savedDocument = documentRepository.save(document);
            log.info("Successfully uploaded and processed document: {}", savedDocument.getId());

            return toDocumentResponseDTO(savedDocument);
        } catch (Exception e) {
            log.error("AI processing or DB save failed for document {}, triggering cleanup of S3 object", originalFilename, e);
            storageService.deleteDocument(storagePath);
            throw e;
        }
    }

    private User fetchUploader(UUID uploaderId) {
        return userRepository.findById(uploaderId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + uploaderId));
    }

    private Document buildDocument(Dossier dossier, User uploader, String filename, String storagePath, DocumentProcessingResult aiResult) {
        DocumentType documentType = null;
        if (aiResult.documentType() != null) {
            documentType = documentTypeRepository.findByName(aiResult.documentType()).orElse(null);
        }

        return Document.builder()
                .dossier(dossier)
                .role(determineRole(aiResult.documentRole()))
                .type(documentType)
                .originalFilename(filename)
                .storagePath(storagePath)
                .extractedText(aiResult.fullText())
                .pageCount(aiResult.pageCount() != null ? aiResult.pageCount() : 1)
                .metadata(mapToMetadataFields(aiResult.extractedFields()))
                .uploader(uploader)
                .build();
    }

    private DocumentRole determineRole(String aiRole) {
        return ROLE_REQUEST.equalsIgnoreCase(aiRole) ? DocumentRole.REQUEST : DocumentRole.EXTERNAL_ATTACHMENT;
    }

    private List<DocumentMetadataField> mapToMetadataFields(List<ExtractedMetadataFieldDTO> extractedFields) {
        if (extractedFields == null) {
            return new ArrayList<>();
        }

        return extractedFields.stream()
                .map(field -> new DocumentMetadataField(
                        field.key(),
                        field.value() != null ? field.value() : "",
                        field.bbox()
                ))
                .toList();
    }
}
