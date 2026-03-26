package com.isdox.back.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.isdox.back.clients.ai.AiService;
import com.isdox.back.clients.ai.dto.AiProcessingResult;
import com.isdox.back.clients.ai.dto.BoundingBoxesResponseDTO;
import com.isdox.back.config.DocumentConfig;
import com.isdox.back.domain.Document;
import com.isdox.back.domain.DocumentType;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.DocumentRole;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.dto.document.DocumentResponseDTO;
import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.exception.DossierNotFoundException;
import com.isdox.back.exception.UserNotFoundException;
import com.isdox.back.repository.DocumentRepository;
import com.isdox.back.repository.DocumentTypeRepository;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.isdox.back.converter.DocumentConverter.toDocumentResponseDTO;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private final DossierRepository dossierRepository;
    private final UserRepository userRepository;
    private final DocumentRepository documentRepository;
    private final DocumentTypeRepository documentTypeRepository;
    private final StorageService storageService;
    private final AiService aiService;
    private final DocumentConfig documentConfig;
    private final ObjectMapper objectMapper;

    @Transactional
    public DocumentResponseDTO uploadDocument(UUID dossierId, MultipartFile file, UUID uploaderId) {
        log.info("Starting document upload for dossier: {} by user: {}", dossierId, uploaderId);

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new BusinessValidationException("File must have an original filename");
        }

        String extension = getExtension(originalFilename);
        if (extension == null || documentConfig.getSupportedExtensions() == null || !documentConfig.getSupportedExtensions().contains(extension)) {
            throw new BusinessValidationException("Unsupported file format. Supported formats: " + documentConfig.getSupportedExtensions());
        }

        Dossier dossier = dossierRepository.findById(dossierId)
                .orElseThrow(() -> new DossierNotFoundException("Dossier not found with ID: " + dossierId));

        if (dossier.getStatus() != DossierStatus.DRAFT) {
            throw new BusinessValidationException("Documents can only be uploaded to DRAFT dossiers");
        }

        User uploader = userRepository.findById(uploaderId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + uploaderId));

        String storagePath = dossierId + "/" + UUID.randomUUID() + "-" + originalFilename;

        storageService.uploadDocument(storagePath, file);

        AiProcessingResult aiResult = aiService.processDocumentAndExtractData(file);

        DocumentType documentType = null;
        if (aiResult.documentType() != null) {
            documentType = documentTypeRepository.findByName(aiResult.documentType()).orElse(null);
        }

        DocumentRole role = DocumentRole.EXTERNAL_ATTACHMENT;
        if ("REQUEST".equalsIgnoreCase(aiResult.documentRole())) {
            role = DocumentRole.REQUEST;
        }

        Map<String, String> stringMetadata = new HashMap<>();
        if (aiResult.metadata() != null) {
            for (Map.Entry<String, Object> entry : aiResult.metadata().entrySet()) {
                stringMetadata.put(entry.getKey(), entry.getValue() != null ? entry.getValue().toString() : "");
            }
        }

        if (aiResult.predefinedTextBoxes() != null || aiResult.citizenTextBoxes() != null) {
            try {
                BoundingBoxesResponseDTO boundingBoxes = new BoundingBoxesResponseDTO(
                        aiResult.predefinedTextBoxes(),
                        aiResult.citizenTextBoxes()
                );
                byte[] boundingBoxesBytes = objectMapper.writeValueAsBytes(boundingBoxes);
                String boundingBoxesStoragePath = storagePath + ".boxes.json";
                storageService.uploadDocumentBytes(boundingBoxesStoragePath, boundingBoxesBytes, "application/json");
                stringMetadata.put("bounding_boxes_path", boundingBoxesStoragePath);
            } catch (Exception e) {
                log.error("Failed to serialize and upload bounding boxes for document {}", storagePath, e);
            }
        }

        Document document = Document.builder()
                .dossier(dossier)
                .role(role)
                .type(documentType)
                .originalFilename(originalFilename)
                .storagePath(storagePath)
                .extractedText(aiResult.fullText())
                .pageCount(aiResult.pageCount() != null ? aiResult.pageCount() : 1)
                .metadata(stringMetadata)
                .uploader(uploader)
                .build();

        Document savedDocument = documentRepository.save(document);
        log.info("Successfully uploaded and processed document: {}", savedDocument.getId());

        return toDocumentResponseDTO(savedDocument);
    }

    private String getExtension(String filename) {
        int dotIndex = filename.lastIndexOf(".");
        return dotIndex > 0 ? filename.substring(dotIndex + 1).toLowerCase() : null;
    }
}
