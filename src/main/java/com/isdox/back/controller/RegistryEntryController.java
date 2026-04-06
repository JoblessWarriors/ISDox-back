package com.isdox.back.controller;

import com.isdox.back.dto.registry.RegistryEntryRequestDTO;
import com.isdox.back.dto.registry.RegistryEntryResponseDTO;
import com.isdox.back.exception.ErrorResponse;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.service.RegistryEntryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/registry-entries")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Registry Management", description = "Endpoints for managing the official institution registry")
public class RegistryEntryController {

    private final RegistryEntryService registryEntryService;

    @Operation(
            summary = "Create a new registry entry",
            description = "Registers a dossier, generates a unique registration number, and routes it to the specified department.",
            responses = {
                    @ApiResponse(responseCode = "201", description = "Registry entry created successfully", content = @Content(schema = @Schema(implementation = RegistryEntryResponseDTO.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid input or malformed request", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "403", description = "Forbidden - requires REGISTRAR role", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "Dossier or Department not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "422", description = "Business validation error (e.g. dossier not in UNREGISTERED status)", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @PostMapping
    @PreAuthorize("hasRole('ROLE_REGISTRAR')")
    public ResponseEntity<RegistryEntryResponseDTO> createRegistryEntry(
            @Valid @RequestBody RegistryEntryRequestDTO requestDTO,
            @AuthenticationPrincipal SecurityUser currentUser) {
        
        log.info("REST request to create registry entry for dossier: {}", requestDTO.dossierId());
        
        RegistryEntryResponseDTO response = registryEntryService.createRegistryEntry(requestDTO, currentUser.getUser().getId());
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
