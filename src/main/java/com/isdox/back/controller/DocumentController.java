package com.isdox.back.controller;

import com.isdox.back.dto.document.DocumentResponseDTO;
import com.isdox.back.exception.ErrorResponse;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dossiers/{dossierId}/documents")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Document Management", description = "Endpoints for managing documents within a dossier")
public class DocumentController {

    private final DocumentService documentService;

    @Operation(
            summary = "Upload a document",
            description = "Uploads a document to a specific DRAFT dossier, triggering AI processing and metadata extraction. All authenticated roles are allowed.",
            responses = {
                    @ApiResponse(responseCode = "201", description = "Document uploaded successfully", content = @Content(schema = @Schema(implementation = DocumentResponseDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid input or malformed request", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "Dossier not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "422", description = "Business validation error (e.g. dossier not in DRAFT status)", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DocumentResponseDTO> uploadDocument(
            @Parameter(description = "ID of the dossier", example = "123e4567-e89b-12d3-a456-426614174000") @PathVariable UUID dossierId,
            @Parameter(description = "Document file to upload", content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE)) @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal SecurityUser currentUser) {

        log.info("REST request to upload document for dossier: {}", dossierId);
        
        DocumentResponseDTO response = documentService.uploadDocument(dossierId, file, currentUser.getUser().getId());
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
