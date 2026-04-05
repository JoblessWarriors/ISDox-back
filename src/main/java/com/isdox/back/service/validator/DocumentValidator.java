package com.isdox.back.service.validator;

import com.isdox.back.config.DocumentConfig;
import com.isdox.back.domain.Document;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.exception.DocumentNotFoundException;
import com.isdox.back.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

import static com.isdox.back.util.FileUtil.getExtension;

@Component
@RequiredArgsConstructor
public class DocumentValidator {

    private final DocumentConfig documentConfig;
    private final DocumentRepository documentRepository;

    public String validateAndGetFilename(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessValidationException("Document file cannot be empty");
        }
        
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new BusinessValidationException("File must have an original filename");
        }
        return originalFilename;
    }

    public String validateAndGetExtension(String filename) {
        String extension = getExtension(filename);
        if (extension == null || documentConfig.getSupportedExtensions() == null || !documentConfig.getSupportedExtensions().contains(extension)) {
            throw new BusinessValidationException("Unsupported file format. Supported formats: " + documentConfig.getSupportedExtensions());
        }
        return extension;
    }

    public Document validateAndFetchDraftDocument(UUID documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + documentId));

        if (document.getDossier().getStatus() != DossierStatus.DRAFT) {
            throw new BusinessValidationException("Action not allowed. Dossier is not in DRAFT status.");
        }
        
        return document;
    }
}
