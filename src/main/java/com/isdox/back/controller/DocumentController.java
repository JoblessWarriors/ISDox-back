package com.isdox.back.controller;

import com.isdox.back.dto.document.DocumentResponseDTO;
import com.isdox.back.dto.document.DocumentUpdateRequestDTO;
import com.isdox.back.exception.BusinessValidationException;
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

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Document Management", description = "Endpoints for managing documents")
public class DocumentController {

    private final DocumentService documentService;

    @Operation(
            summary = "Upload a document",
            description = "Uploads a document to a specific DRAFT dossier, triggering AI processing and metadata extraction. Specialists can also upload response documents to IN_WORK dossiers. All authenticated roles are allowed.",
            responses = {
                    @ApiResponse(responseCode = "201", description = "Document uploaded successfully", content = @Content(schema = @Schema(implementation = DocumentResponseDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid input or malformed request", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "Dossier not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "422", description = "Business validation error (e.g. dossier not in DRAFT status)", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @PostMapping(value = "/dossiers/{dossierId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DocumentResponseDTO> uploadDocument(
            @Parameter(description = "ID of the dossier", example = "123e4567-e89b-12d3-a456-426614174000") @PathVariable UUID dossierId,
            @Parameter(description = "Document file to upload", content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE)) @RequestParam("file") MultipartFile file,
            @Parameter(description = "Optional ID of the document type (used for Specialist responses)") @RequestParam(value = "documentTypeId", required = false) UUID documentTypeId,
            @AuthenticationPrincipal SecurityUser currentUser) {

        log.info("REST request to upload document for dossier: {}", dossierId);
        
        DocumentResponseDTO response = documentService.uploadDocument(dossierId, file, documentTypeId, currentUser.getUser().getId());
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Update document AI data",
            description = "Updates the AI-extracted data of a document. Includes a dirty check optimization.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Document updated successfully", content = @Content(schema = @Schema(implementation = DocumentResponseDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid input or malformed request", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "Document not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "422", description = "Business validation error (e.g. dossier not in DRAFT status)", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @PutMapping("/documents/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DocumentResponseDTO> updateDocument(
            @Parameter(description = "ID of the document") @PathVariable UUID id,
            @RequestBody DocumentUpdateRequestDTO dto) {

        log.info("REST request to update document: {}", id);

        if (dto.id() != null && !id.equals(dto.id())) {
            throw new BusinessValidationException("Document ID in the request body must match the ID in the URL path.");
        }

        DocumentResponseDTO response = documentService.updateDocument(id, dto);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Delete a document",
            description = "Deletes a document from a DRAFT dossier and cleans up storage.",
            responses = {
                    @ApiResponse(responseCode = "204", description = "Document deleted successfully"),
                    @ApiResponse(responseCode = "422", description = "Business validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "Document not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @DeleteMapping("/documents/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteDocument(
            @Parameter(description = "ID of the document") @PathVariable UUID id) {

        log.info("REST request to delete document: {}", id);
        documentService.deleteDocument(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Get document preview image",
            description = "Returns an HTTP 302 redirect to a short-lived S3 presigned URL serving the generated preview image.",
            responses = {
                    @ApiResponse(responseCode = "302", description = "Redirect to the presigned URL"),
                    @ApiResponse(responseCode = "404", description = "Document not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "422", description = "Preview not available for this document", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @GetMapping("/documents/{id}/preview")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> getDocumentPreview(@Parameter(description = "ID of the document") @PathVariable UUID id) {
        log.info("REST request to get preview for document: {}", id);
        String presignedUrl = documentService.getDocumentPreviewUrl(id);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(presignedUrl)).build();
    }

    @Operation(
            summary = "Get original document file",
            description = "Returns an HTTP 302 redirect to a short-lived S3 presigned URL for accessing the original document file.",
            responses = {
                    @ApiResponse(responseCode = "302", description = "Redirect to the presigned URL"),
                    @ApiResponse(responseCode = "404", description = "Document not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @GetMapping("/documents/{id}/file")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> getDocumentFile(@Parameter(description = "ID of the document") @PathVariable UUID id) {
        log.info("REST request to get file for document: {}", id);
        String presignedUrl = documentService.getDocumentDownloadUrl(id);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(presignedUrl)).build();
    }
}
