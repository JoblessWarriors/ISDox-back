package com.isdox.back.service;

import com.isdox.back.clients.extraction.dto.ExtractedFieldDTO;
import com.isdox.back.domain.Document;
import com.isdox.back.domain.DocumentMetadataField;
import com.isdox.back.domain.DocumentType;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.AuditAction;
import com.isdox.back.domain.enums.DocumentRole;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.domain.enums.FraudRiskLevel;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.dto.document.DocumentProcessingResult;
import com.isdox.back.dto.document.DocumentResponseDTO;
import com.isdox.back.dto.document.DocumentUpdateRequestDTO;
import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.exception.DocumentNotFoundException;
import com.isdox.back.exception.UserNotFoundException;
import com.isdox.back.repository.DepartmentRepository;
import com.isdox.back.repository.DocumentRepository;
import com.isdox.back.repository.DocumentTypeRepository;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.service.validator.DocumentValidator;
import com.isdox.back.service.validator.DossierValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.isdox.back.converter.DocumentConverter.toDocumentResponseDTO;
import static com.isdox.back.util.AppConstants.EXT_DOCX;
import static com.isdox.back.util.AppConstants.EXT_PDF;
import static com.isdox.back.util.AppConstants.IMAGE_JPEG_VALUE;
import static com.isdox.back.util.AppConstants.PREVIEWABLE_IMAGE_EXTENSIONS;
import static org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive;
import static org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private static final String STORAGE_PATH_FORMAT = "%s/%s-%s";
    private static final String PREVIEW_PATH_FORMAT = "previews/%s-%s-preview.jpg";
    private static final Duration PRESIGNED_URL_EXPIRY = Duration.ofHours(1);

    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final DocumentTypeRepository documentTypeRepository;
    private final DossierRepository dossierRepository;
    private final DepartmentRepository departmentRepository;
    private final StorageService storageService;
    private final DocumentAnalyzerService documentAnalyzerService;
    private final DocumentValidator documentValidator;
    private final DossierValidator dossierValidator;
    private final ImageProcessingService imageProcessingService;
    private final AuditLogService auditLogService;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;

    @Transactional
    public DocumentResponseDTO uploadDocument(UUID dossierId, MultipartFile file, UUID documentTypeId, UUID uploaderId) {
        log.info("Starting document upload for dossier: {} by user: {}", dossierId, uploaderId);

        String originalFilename = documentValidator.validateAndGetFilename(file);
        String extension = documentValidator.validateAndGetExtension(originalFilename);

        Dossier dossier = dossierValidator.fetchDossier(dossierId);
        User uploader = fetchUploader(uploaderId);

        dossierValidator.validateUploadAllowed(dossier, uploader);

        boolean isSpecialistResponse = dossier.getStatus() == DossierStatus.IN_WORK &&
                                       uploader.getRoles() != null &&
                                       uploader.getRoles().contains(UserRole.SPECIALIST);

        if (documentTypeId != null && !isSpecialistResponse) {
            throw new BusinessValidationException("Explicitly providing a document type is only allowed for Specialist responses on IN_WORK dossiers.");
        }

        String storagePath = String.format(STORAGE_PATH_FORMAT, dossierId, UUID.randomUUID(), originalFilename);
        storageService.uploadDocument(storagePath, file);

        String firstPagePreviewPath = null;
        try {
            String previewPath = String.format(PREVIEW_PATH_FORMAT, dossierId, UUID.randomUUID());

            if (EXT_PDF.equals(extension)) {
                byte[] previewBytes = imageProcessingService.generatePdfPreview(file);
                storageService.uploadDocumentPreview(previewPath, previewBytes, IMAGE_JPEG_VALUE);
                firstPagePreviewPath = previewPath;
            } else if (EXT_DOCX.equals(extension)) {
                byte[] previewBytes = imageProcessingService.generateDocxPreview(file);
                storageService.uploadDocumentPreview(previewPath, previewBytes, IMAGE_JPEG_VALUE);
                firstPagePreviewPath = previewPath;
            } else if (PREVIEWABLE_IMAGE_EXTENSIONS.contains(extension)) {
                byte[] previewBytes = imageProcessingService.generateImagePreview(file);
                storageService.uploadDocumentPreview(previewPath, previewBytes, IMAGE_JPEG_VALUE);
                firstPagePreviewPath = previewPath;
            }
        } catch (Exception e) {
            log.warn("Failed to generate preview for document: {}", originalFilename, e);
        }

        try {
            DocumentProcessingResult aiResult = documentAnalyzerService.processDocumentAndExtractData(file);

            if (dossier.getDepartment() == null && aiResult.department() != null && !aiResult.department().isBlank()) {
                String normalizedDepartment = formatSnakeToTitleCase(aiResult.department());
                departmentRepository.findByNameIgnoreCase(normalizedDepartment).ifPresent(department -> {
                    dossier.setDepartment(department);
                    dossierRepository.save(dossier);
                    log.info("Set department {} on dossier {}", department.getName(), dossier.getId());
                });
            }

            Document document = buildDocument(dossier, uploader, originalFilename, storagePath, aiResult, documentTypeId, isSpecialistResponse);
            document.setFirstPagePreviewPath(firstPagePreviewPath);

            Document savedDocument = documentRepository.save(document);
            log.info("Successfully uploaded and processed document: {}", savedDocument.getId());

            eventPublisher.publishEvent(new com.isdox.back.event.DocumentProcessedEvent(this, savedDocument, aiResult));

            return toDocumentResponseDTO(savedDocument);
        } catch (Exception e) {
            log.error("AI processing or DB save failed for document {}, triggering cleanup of S3 object", originalFilename, e);
            storageService.deleteDocument(storagePath);
            if (firstPagePreviewPath != null) {
                storageService.deleteDocumentAsync(firstPagePreviewPath);
            }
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
        String previewPath = document.getFirstPagePreviewPath();

        documentRepository.delete(document);
        
        if (isSynchronizationActive()) {
            registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    storageService.deleteDocumentAsync(storagePath);
                    if (previewPath != null && !previewPath.isBlank()) {
                        storageService.deleteDocumentAsync(previewPath);
                    }
                }
            });
        } else {
            storageService.deleteDocumentAsync(storagePath);
            if (previewPath != null && !previewPath.isBlank()) {
                storageService.deleteDocumentAsync(previewPath);
            }
        }
        
        log.info("Successfully deleted document: {}", id);
    }

    @Transactional(readOnly = true)
    public String getDocumentPreviewUrl(UUID id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + id));

        if (document.getFirstPagePreviewPath() == null || document.getFirstPagePreviewPath().isEmpty()) {
            throw new BusinessValidationException("Preview is not available for this document.");
        }

        return storageService.generatePresignedUrl(document.getFirstPagePreviewPath(), PRESIGNED_URL_EXPIRY);
    }

    @Transactional(readOnly = true)
    public String getDocumentDownloadUrl(UUID id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + id));

        return storageService.generatePresignedUrl(document.getStoragePath(), PRESIGNED_URL_EXPIRY);
    }

    @Transactional(readOnly = true)
    public Map<UUID, String> getDossierDocumentPreviews(UUID dossierId) {
        dossierValidator.validateExists(dossierId);
        
        return documentRepository.findByDossierId(dossierId).stream()
                .filter(doc -> doc.getFirstPagePreviewPath() != null && !doc.getFirstPagePreviewPath().isEmpty())
                .collect(Collectors.toMap(
                        Document::getId,
                        doc -> storageService.generatePresignedUrl(doc.getFirstPagePreviewPath(), PRESIGNED_URL_EXPIRY)
                ));
    }

    @Transactional(readOnly = true)
    public Map<UUID, String> getDossierDocumentUrls(UUID dossierId, SecurityUser currentUser, String ipAddress) {
        Dossier dossier = dossierValidator.fetchDossier(dossierId);
        
        auditLogService.logAction(
                dossier.getInstitutionId(),
                currentUser.getUser().getId(),
                currentUser.getUsername(),
                AuditAction.VIEW,
                "Dossier",
                dossier.getId().toString(),
                "Viewed documents",
                ipAddress
        );

        return documentRepository.findByDossierId(dossierId).stream()
                .filter(doc -> doc.getStoragePath() != null && !doc.getStoragePath().isEmpty())
                .collect(Collectors.toMap(
                        Document::getId,
                        doc -> storageService.generatePresignedUrl(doc.getStoragePath(), PRESIGNED_URL_EXPIRY)
                ));
    }

    private User fetchUploader(UUID uploaderId) {
        return userRepository.findById(uploaderId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + uploaderId));
    }

    private Document buildDocument(Dossier dossier, User uploader, String filename, String storagePath, DocumentProcessingResult aiResult, UUID explicitlyProvidedTypeId, boolean isSpecialistResponse) {
        DocumentType documentType = null;
        if (explicitlyProvidedTypeId != null) {
            documentType = documentTypeRepository.findById(explicitlyProvidedTypeId)
                    .orElseThrow(() -> new BusinessValidationException("DocumentType not found with ID: " + explicitlyProvidedTypeId));
        } else if (aiResult.documentType() != null) {
            String rawType = aiResult.documentType();
            String normalizedDocType = formatSnakeToTitleCase(rawType);
            documentType = documentTypeRepository.findByNameIgnoreCase(rawType)
                    .or(() -> documentTypeRepository.findByNameIgnoreCase(normalizedDocType))
                    .or(() -> documentTypeRepository.findByNameIgnoreCase(rawType.replace("_", " ")))
                    .or(() -> documentTypeRepository.findByNameIgnoreCase(rawType.replace(" ", "_")))
                    .orElse(null);

            if (documentType == null) {
                documentType = documentTypeRepository.findAll().stream()
                        .filter(dt -> dt.getName().toLowerCase().startsWith(rawType.toLowerCase()) || 
                                      rawType.toLowerCase().startsWith(dt.getName().toLowerCase()) ||
                                      dt.getName().toLowerCase().replace("_", " ").startsWith(rawType.toLowerCase().replace("_", " ")))
                        .findFirst()
                        .orElse(null);
            }
        }

        FraudRiskLevel riskLevel = FraudRiskLevel.LOW;
        try {
            if (aiResult.fraudRiskLevel() != null && !aiResult.fraudRiskLevel().equalsIgnoreCase("NOT_ANALYZED")) {
                riskLevel = FraudRiskLevel.valueOf(aiResult.fraudRiskLevel().toUpperCase());
            }
        } catch (IllegalArgumentException e) {
            log.warn("Invalid fraud risk level returned from AI: {}", aiResult.fraudRiskLevel());
        }

        String riskReport = aiResult.fraudTotalFindings() != null && aiResult.fraudTotalFindings() > 0 ?
                String.format("AI Fraud Analysis reported %d findings. Score: %s", aiResult.fraudTotalFindings(), aiResult.fraudRiskScore()) : null;

        return Document.builder()
                .dossier(dossier)
                .role(isSpecialistResponse ? DocumentRole.RESPONSE : determineRole(aiResult.documentRole()))
                .type(documentType)
                .originalFilename(filename)
                .storagePath(storagePath)
                .extractedText(aiResult.fullText())
                .pageCount(aiResult.pageCount() != null ? aiResult.pageCount() : 1)
                .metadata(buildMetadataFields(aiResult))
                .fraudRiskLevel(riskLevel)
                .fraudReport(riskReport)
                .uploader(uploader)
                .build();
    }

    private DocumentRole determineRole(String aiRole) {
        if ("request".equalsIgnoreCase(aiRole)) {
            return DocumentRole.REQUEST;
        } else if ("attachment".equalsIgnoreCase(aiRole)) {
            return DocumentRole.EXTERNAL_ATTACHMENT;
        }
        return DocumentRole.EXTERNAL_ATTACHMENT;
    }

    private List<DocumentMetadataField> buildMetadataFields(DocumentProcessingResult aiResult) {
        List<DocumentMetadataField> metadataFields = new ArrayList<>();

        if (aiResult.extractionResponse() != null) {
            var extraction = aiResult.extractionResponse();
            
            if (extraction.standardFields() != null) {
                mapStandardField(metadataFields, "cnp", extraction.standardFields().cnp());
                mapStandardField(metadataFields, "nume_prenume", extraction.standardFields().numePrenume());
                mapStandardField(metadataFields, "serie_buletin", extraction.standardFields().serieBuletin());
                mapStandardField(metadataFields, "nr_buletin", extraction.standardFields().nrBuletin());
                mapStandardField(metadataFields, "eliberat_de", extraction.standardFields().eliberatDe());
                mapStandardField(metadataFields, "judet", extraction.standardFields().judet());
                mapStandardField(metadataFields, "localitate", extraction.standardFields().localitate());
                mapStandardField(metadataFields, "strada", extraction.standardFields().strada());
                mapStandardField(metadataFields, "numar", extraction.standardFields().numar());
                mapStandardField(metadataFields, "bloc", extraction.standardFields().bloc());
                mapStandardField(metadataFields, "scara", extraction.standardFields().scara());
                mapStandardField(metadataFields, "etaj", extraction.standardFields().etaj());
                mapStandardField(metadataFields, "apartament", extraction.standardFields().apartament());
                mapStandardField(metadataFields, "cod_postal", extraction.standardFields().codPostal());
                mapStandardField(metadataFields, "telefon", extraction.standardFields().telefon());
                mapStandardField(metadataFields, "email", extraction.standardFields().email());
                mapStandardField(metadataFields, "nr_document", extraction.standardFields().nrDocument());
                mapStandardField(metadataFields, "data_document", extraction.standardFields().dataDocument());
                mapStandardField(metadataFields, "cui", extraction.standardFields().cui());
            }

            if (extraction.otherImportantInformation() != null) {
                extraction.otherImportantInformation().forEach((key, field) -> 
                        mapStandardField(metadataFields, key, field)
                );
            }

            if (extraction.emptyFields() != null && !extraction.emptyFields().isEmpty()) {
                extraction.emptyFields().forEach(emptyField -> metadataFields.add(new DocumentMetadataField(emptyField, "", null)));
            }
            if (extraction.feedback() != null && !extraction.feedback().isBlank()) {
                metadataFields.add(new DocumentMetadataField("Feedback", extraction.feedback(), null));
            }
        }

        if (Boolean.TRUE.equals(aiResult.hasStamp())) {
            metadataFields.add(new DocumentMetadataField("has_stamp", "true", null));
            metadataFields.add(new DocumentMetadataField("stamp_count", String.valueOf(aiResult.stampCount()), null));
        }

        if (Boolean.TRUE.equals(aiResult.hasSignature())) {
            metadataFields.add(new DocumentMetadataField("has_signature", "true", null));
            metadataFields.add(new DocumentMetadataField("signature_count", String.valueOf(aiResult.signatureCount()), null));
        }

        if (Boolean.TRUE.equals(aiResult.isCi())) {
            metadataFields.add(new DocumentMetadataField("is_ci", "true", null));
            metadataFields.add(new DocumentMetadataField("ci_type", aiResult.ciType(), null));
            metadataFields.add(new DocumentMetadataField("ci_confidence", String.valueOf(aiResult.ciConfidence()), null));
        }

        return metadataFields;
    }

    private void mapStandardField(List<DocumentMetadataField> list, String key, ExtractedFieldDTO field) {
        if (field != null && field.filled()) {
            list.add(new DocumentMetadataField(
                    field.displayLabel() != null ? field.displayLabel() : key,
                    field.value() != null ? field.value() : "",
                    field.bboxes() != null && !field.bboxes().isEmpty() ? field.bboxes().getFirst() : null
            ));
        }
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

    private String formatSnakeToTitleCase(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        return Arrays.stream(input.split("_"))
                .filter(word -> !word.isEmpty())
                .map(word -> word.substring(0, 1).toUpperCase() + word.substring(1).toLowerCase())
                .collect(Collectors.joining(" "));
    }
}
