package com.isdox.back.event;

import com.isdox.back.domain.Document;
import com.isdox.back.dto.document.DocumentProcessingResult;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class DocumentProcessedEvent extends ApplicationEvent {
    private final Document document;
    private final DocumentProcessingResult aiResult;

    public DocumentProcessedEvent(Object source, Document document, DocumentProcessingResult aiResult) {
        super(source);
        this.document = document;
        this.aiResult = aiResult;
    }
}
