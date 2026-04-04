package com.isdox.back.converter;

import com.isdox.back.domain.DocumentType;
import com.isdox.back.dto.document.DocumentTypeResponseDTO;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.HashSet;

import static com.isdox.back.converter.DepartmentConverter.toDepartmentResponseDTO;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DocumentTypeConverter {

    public static DocumentTypeResponseDTO toDocumentTypeResponseDTO(DocumentType documentType) {
        if (documentType == null) {
            return null;
        }

        return new DocumentTypeResponseDTO(
                documentType.getId(),
                documentType.getName(),
                documentType.getRetentionYears(),
                toDepartmentResponseDTO(documentType.getDefaultDepartment()),
                documentType.getRequiredAttachmentTypes() != null ? new HashSet<>(documentType.getRequiredAttachmentTypes()) : null
        );
    }
}
