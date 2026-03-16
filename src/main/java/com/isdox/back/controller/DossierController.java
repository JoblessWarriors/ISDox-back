package com.isdox.back.controller;

import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.dto.DossierResponseDTO;
import com.isdox.back.repository.specification.DossierSpecification;
import com.isdox.back.service.DossierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dossiers")
@RequiredArgsConstructor
@Tag(name = "Dossiers", description = "Dossier management API")
public class DossierController {

    private final DossierService dossierService;

    @PostMapping
    @Operation(summary = "Create an empty Draft Dossier", description = "Initializes a new Dossier with DRAFT status")
    @ApiResponse(responseCode = "201", description = "Draft Dossier successfully created")
    public ResponseEntity<DossierResponseDTO> createDraftDossier() {
        DossierResponseDTO response = dossierService.createDraftDossier();
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Retrieve Dossiers", description = "Fetches a paginated list of dossiers with optional filtering")
    @ApiResponse(responseCode = "200", description = "List of dossiers retrieved successfully")
    public ResponseEntity<Page<DossierResponseDTO>> getDossiers(
            @Parameter(description = "Filter by Dossier ID") @RequestParam(required = false) UUID id,
            @Parameter(description = "Filter by Dossier Status") @RequestParam(required = false) DossierStatus status,
            @Parameter(description = "Filter by Department ID") @RequestParam(required = false) UUID departmentId,
            @Parameter(description = "Filter by Assigned Specialist ID") @RequestParam(required = false) UUID assignedSpecialistId,
            @Parameter(description = "Filter by Creator ID") @RequestParam(required = false) UUID createdBy,
            @Parameter(description = "Filter by Created After timestamp") @RequestParam(required = false) Instant createdAfter,
            @Parameter(description = "Filter by Created Before timestamp") @RequestParam(required = false) Instant createdBefore,
            @ParameterObject Pageable pageable
    ) {
        DossierSpecification spec = new DossierSpecification(id, status, departmentId, assignedSpecialistId, createdBy, createdAfter, createdBefore);
        Page<DossierResponseDTO> dossiers = dossierService.getDossiers(spec, pageable);
        return ResponseEntity.ok(dossiers);
    }
}
