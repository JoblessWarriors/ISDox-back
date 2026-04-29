package com.isdox.back.controller;

import com.isdox.back.dto.document.DocumentTypeResponseDTO;
import com.isdox.back.service.DocumentTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/document-types")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Document Types", description = "Management API for document types")
public class DocumentTypeController {

    private final DocumentTypeService documentTypeService;

    @Operation(
            summary = "Get all document types",
            description = "Retrieves a list of all document types available for the current institution.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "List of document types successfully retrieved"),
                    @ApiResponse(responseCode = "403", description = "Forbidden - Unauthenticated or lack of permissions")
            }
    )
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<DocumentTypeResponseDTO>> getAllDocumentTypes() {
        log.info("REST request to get all document types");
        return ResponseEntity.ok(documentTypeService.getAllDocumentTypes());
    }
}
