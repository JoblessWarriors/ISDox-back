package com.isdox.back.converter;

import com.isdox.back.domain.Document;
import com.isdox.back.dto.document.DocumentResponseDTO;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;

import static com.isdox.back.converter.DocumentTypeConverter.toDocumentTypeResponseDTO;
import static com.isdox.back.converter.UserConverter.toUserResponseDTO;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DocumentConverter {

    public static DocumentResponseDTO toDocumentResponseDTO(Document document) {
        if (document == null) {
            return null;
        }

        return new DocumentResponseDTO(
                document.getId(),
                document.getRole(),
                toDocumentTypeResponseDTO(document.getType()),
                document.getOriginalFilename(),
                document.getStoragePath(),
                document.getExtractedText(),
                document.isIndexedForSearch(),
                document.getMetadata() != null ? new ArrayList<>(document.getMetadata()) : null,
                document.getPageCount(),
                document.getFraudRiskLevel(),
                document.getFraudReport(),
                toUserResponseDTO(document.getUploader())
        );
    }
}
