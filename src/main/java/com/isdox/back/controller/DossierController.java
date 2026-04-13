package com.isdox.back.controller;

import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.dossier.*;
import com.isdox.back.exception.ErrorResponse;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.service.DocumentService;
import com.isdox.back.service.DossierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dossiers")
@RequiredArgsConstructor
@Tag(name = "Dossiers", description = "Dossier management API")
@Slf4j
public class DossierController {

    private final DossierService dossierService;
    private final DocumentService documentService;

    @PreAuthorize("isAuthenticated()")
    @PostMapping
    @Operation(summary = "Create an empty Draft Dossier", description = "Initializes a new Dossier with DRAFT status")
    @ApiResponse(responseCode = "201", description = "Draft Dossier successfully created")
    public ResponseEntity<DossierResponseDTO> createDraftDossier() {
        DossierResponseDTO response = dossierService.createDraftDossier();
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    @Operation(summary = "Retrieve Dossiers", description = "Fetches a paginated list of dossiers with optional filtering")
    @ApiResponse(responseCode = "200", description = "List of dossiers retrieved successfully")
    public ResponseEntity<Page<DossierResponseDTO>> getDossiers(
            @Parameter(description = "Filter by Dossier ID") @RequestParam(required = false) UUID id,
            @Parameter(description = "Filter by Dossier Status") @RequestParam(required = false) DossierStatus status,
            @Parameter(description = "Filter by Department ID") @RequestParam(required = false) UUID departmentId,
            @Parameter(description = "Filter by Assigned Specialist ID") @RequestParam(required = false) UUID assignedSpecialistId,
            @Parameter(description = "Filter by Creator ID") @RequestParam(required = false) UUID createdBy,
            @Parameter(description = "Filter by Created After timestamp (alias: startDate)") @RequestParam(required = false) Instant createdAfter,
            @Parameter(description = "Filter by Created Before timestamp (alias: endDate)") @RequestParam(required = false) Instant createdBefore,
            @Parameter(description = "Filter by Start Date (maps to createdAfter)") @RequestParam(required = false) Instant startDate,
            @Parameter(description = "Filter by End Date (maps to createdBefore)") @RequestParam(required = false) Instant endDate,
            @Parameter(description = "Filter by Registration Number") @RequestParam(required = false) Long registrationNumber,
            @Parameter(description = "Filter by CNP") @RequestParam(required = false) String cnp,
            @Parameter(description = "Filter by Name") @RequestParam(required = false) String name,
            @ParameterObject Pageable pageable,
            @AuthenticationPrincipal SecurityUser currentUser
    ) {
        boolean isStrictlyOperator = currentUser.getUser().getRoles().size() == 1 && 
                                     currentUser.getUser().getRoles().contains(UserRole.OPERATOR);
                                     
        if (isStrictlyOperator) {
            if (createdBy != null && !createdBy.equals(currentUser.getUser().getId())) {
                log.warn("User {} attempted to view dossiers created by {}", currentUser.getUser().getId(), createdBy);
            }
            createdBy = currentUser.getUser().getId();
        }
        
        Instant actualCreatedAfter = startDate != null ? startDate : createdAfter;
        Instant actualCreatedBefore = endDate != null ? endDate : createdBefore;

        DossierSearchCriteria criteria = new DossierSearchCriteria(
                id, status, departmentId, assignedSpecialistId, createdBy, actualCreatedAfter, actualCreatedBefore, registrationNumber, cnp, name
        );
        Page<DossierResponseDTO> dossiers = dossierService.getDossiers(criteria, pageable, currentUser);
        return ResponseEntity.ok(dossiers);
    }

    @Operation(
            summary = "Delete a draft dossier",
            description = "Deletes a dossier in DRAFT status. Associated documents are deleted and storage is cleaned up.",
            responses = {
                    @ApiResponse(responseCode = "204", description = "Dossier deleted successfully"),
                    @ApiResponse(responseCode = "422", description = "Business validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "Dossier not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteDossier(
            @Parameter(description = "ID of the dossier") @PathVariable UUID id) {

        log.info("REST request to delete dossier: {}", id);
        dossierService.deleteDossier(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Update Dossier status",
            description = "Updates the status of a dossier, e.g. from DRAFT to UNREGISTERED. Requires at least one attached document.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Status updated successfully"),
                    @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "422", description = "Business validation error (e.g. no documents or invalid transition)", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "Dossier not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @PatchMapping("/{id}/status")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DossierResponseDTO> updateDossierStatus(
            @Parameter(description = "ID of the dossier") @PathVariable UUID id,
            @Valid @RequestBody DossierStatusUpdateDTO statusUpdateDTO,
            @AuthenticationPrincipal SecurityUser currentUser,
            HttpServletRequest request) {

        log.info("REST request to update dossier {} status to {}", id, statusUpdateDTO.status());
        DossierResponseDTO updatedDossier = dossierService.updateDossierStatus(id, statusUpdateDTO.status(), currentUser, request.getRemoteAddr());
        return ResponseEntity.ok(updatedDossier);
    }

    @Operation(
            summary = "Bulk Update Dossier status",
            description = "Bulk updates the status of multiple dossiers (e.g., ARCHIVED) and returns a PDF of their physical labels.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Status updated successfully, PDF labels returned"),
                    @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "422", description = "Business validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "403", description = "Forbidden - Requires ARCHIVIST role", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @PatchMapping("/bulk/status")
    @PreAuthorize("hasRole('ARCHIVIST')")
    public ResponseEntity<byte[]> bulkUpdateDossierStatus(
            @Valid @RequestBody BulkDossierStatusUpdateDTO dto,
            @AuthenticationPrincipal SecurityUser currentUser,
            HttpServletRequest request) {

        log.info("REST request to bulk update dossiers status to {}", dto.status());
        byte[] pdfLabels = dossierService.bulkUpdateDossierStatus(dto.dossierIds(), dto.status(), currentUser, request.getRemoteAddr());

        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_TYPE, "application/pdf")
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"etichete_arhiva.pdf\"")
                .body(pdfLabels);
    }

    @GetMapping("/{id}/document-previews")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get document previews for a dossier", description = "Returns a map of document IDs to their short-lived S3 presigned preview URLs.")
    @ApiResponse(responseCode = "200", description = "Map of document previews retrieved successfully")
    public ResponseEntity<Map<UUID, String>> getDossierDocumentPreviews(@Parameter(description = "ID of the dossier") @PathVariable UUID id) {
        log.info("REST request to get document previews for dossier: {}", id);
        return ResponseEntity.ok(documentService.getDossierDocumentPreviews(id));
    }

    @GetMapping("/{id}/document-urls")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get document URLs for a dossier", description = "Returns a map of document IDs to their short-lived S3 presigned URLs for original documents.")
    @ApiResponse(responseCode = "200", description = "Map of document URLs retrieved successfully")
    public ResponseEntity<Map<UUID, String>> getDossierDocumentUrls(
            @Parameter(description = "ID of the dossier") @PathVariable UUID id,
            @AuthenticationPrincipal SecurityUser currentUser,
            HttpServletRequest request) {
        log.info("REST request to get document URLs for dossier: {}", id);
        return ResponseEntity.ok(documentService.getDossierDocumentUrls(id, currentUser, request.getRemoteAddr()));
    }

    @Operation(
            summary = "Dispatch response email",
            description = "Sends an email to the citizen with the RESPONSE document from the dossier attached. Requires at least one RESPONSE document.",
            responses = {
                    @ApiResponse(responseCode = "204", description = "Email dispatched successfully"),
                    @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "422", description = "Business validation error (e.g. no RESPONSE document)", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "Dossier not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @PostMapping("/{id}/emails")
    @PreAuthorize("hasRole('SPECIALIST')")
    public ResponseEntity<Void> dispatchResponseEmail(
            @Parameter(description = "ID of the dossier") @PathVariable UUID id,
            @Valid @RequestBody EmailDispatchRequestDTO emailRequest,
            @AuthenticationPrincipal SecurityUser currentUser,
            HttpServletRequest request) {

        log.info("REST request to dispatch response email for dossier: {}", id);
        dossierService.dispatchResponseEmail(id, emailRequest, currentUser, request.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }
}