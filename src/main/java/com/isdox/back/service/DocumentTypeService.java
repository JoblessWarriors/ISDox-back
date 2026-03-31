package com.isdox.back.service;

import com.isdox.back.converter.DocumentTypeConverter;
import com.isdox.back.dto.document.DocumentTypeResponseDTO;
import com.isdox.back.repository.DocumentTypeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentTypeService {

    private final DocumentTypeRepository documentTypeRepository;

    @Transactional(readOnly = true)
    public List<DocumentTypeResponseDTO> getAllDocumentTypes() {
        log.info("Fetching all document types for the current institution");

        return documentTypeRepository.findAllWithDetails().stream()
                .map(DocumentTypeConverter::toDocumentTypeResponseDTO)
                .toList();
    }
}
