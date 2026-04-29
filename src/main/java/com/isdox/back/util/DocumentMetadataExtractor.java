package com.isdox.back.util;

import com.isdox.back.domain.Document;
import com.isdox.back.domain.DocumentMetadataField;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Optional;

import static com.isdox.back.util.AppConstants.META_KEY_NAME;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DocumentMetadataExtractor {

    public static Optional<String> extractSenderName(Document requestDocument) {
        if (requestDocument.getMetadata() == null) {
            return Optional.empty();
        }
        return requestDocument.getMetadata().stream()
                .filter(meta -> META_KEY_NAME.equals(meta.key()))
                .map(DocumentMetadataField::value)
                .filter(name -> name != null && !name.isBlank())
                .findFirst();
    }

    public static String extractSender(Document requestDocument) {
        return extractSenderName(requestDocument)
                .orElse(requestDocument.getOriginalFilename());
    }

    public static String extractSummary(Document requestDocument) {
        String summary = requestDocument.getExtractedText();
        if (summary == null || summary.isBlank()) {
            return "N/A";
        }
        return summary.length() > 500 ? summary.substring(0, 497) + "..." : summary;
    }
}
