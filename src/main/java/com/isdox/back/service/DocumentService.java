package com.isdox.back.service;

import com.isdox.back.clients.extraction.dto.ExtractedMetadataFieldDTO;
import com.isdox.back.domain.Document;
import com.isdox.back.domain.DocumentMetadataField;
import com.isdox.back.domain.DocumentType;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.DocumentRole;
import com.isdox.back.dto.document.DocumentProcessingResult;
import com.isdox.back.dto.document.DocumentResponseDTO;
import com.isdox.back.dto.document.DocumentUpdateRequestDTO;
import com.isdox.back.exception.BusinessValidationException;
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
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static com.isdox.back.converter.DocumentConverter.toDocumentResponseDTO;
import static org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive;
import static org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization;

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

    @Transactional
    public DocumentResponseDTO updateDocument(UUID id, DocumentUpdateRequestDTO dto) {
        log.info("Updating document: {}", id);

        Document document = documentValidator.validateAndFetchDraftDocument(id);

        if (isDocumentUnchanged(document, dto)) {
            log.info("No changes detected for document {}. Skipping DB update.", id);
            return toDocumentResponseDTO(document);
        }

        applyUpdatesToDocument(document, dto);

        Document savedDocument = documentRepository.save(document);
        log.info("Successfully updated document: {}", savedDocument.getId());

        return toDocumentResponseDTO(savedDocument);
    }

    @Transactional
    public void deleteDocument(UUID id) {
        log.info("Deleting document: {}", id);

        Document document = documentValidator.validateAndFetchDraftDocument(id);
        String storagePath = document.getStoragePath();

        documentRepository.delete(document);
        
        if (isSynchronizationActive()) {
            registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    storageService.deleteDocumentAsync(storagePath);
                }
            });
        } else {
            storageService.deleteDocumentAsync(storagePath);
        }
        
        log.info("Successfully deleted document: {}", id);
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

    private boolean isDocumentUnchanged(Document document, DocumentUpdateRequestDTO dto) {
        UUID currentTypeId = document.getType() != null ? document.getType().getId() : null;
        UUID newTypeId = dto.type() != null ? dto.type().id() : null;

        boolean metadataUnchanged = dto.metadata() == null || Objects.equals(document.getMetadata(), dto.metadata());

        return Objects.equals(document.getExtractedText(), dto.extractedText()) &&
               metadataUnchanged &&
               Objects.equals(currentTypeId, newTypeId);
    }

    private void applyUpdatesToDocument(Document document, DocumentUpdateRequestDTO dto) {
        document.setExtractedText(dto.extractedText());
        
        if (dto.metadata() != null) {
            document.setMetadata(new ArrayList<>(dto.metadata()));
        }

        UUID currentTypeId = document.getType() != null ? document.getType().getId() : null;
        UUID newTypeId = dto.type() != null ? dto.type().id() : null;

        if (!Objects.equals(currentTypeId, newTypeId)) {
            if (newTypeId != null) {
                DocumentType type = documentTypeRepository.findById(newTypeId)
                        .orElseThrow(() -> new BusinessValidationException("DocumentType not found with ID: " + newTypeId));
                document.setType(type);
            } else {
                document.setType(null);
            }
        }
    }
}
