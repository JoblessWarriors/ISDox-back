package com.isdox.back.controller;

import com.isdox.back.dto.department.DepartmentCreateRequestDTO;
import com.isdox.back.dto.department.DepartmentResponseDTO;
import com.isdox.back.dto.department.DepartmentUpdateRequestDTO;
import com.isdox.back.exception.ErrorResponse;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.service.DepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/departments")
@RequiredArgsConstructor
@Tag(name = "Departments", description = "Endpoints for managing institutional departments")
@SecurityRequirement(name = "bearerAuth")
@Slf4j
public class DepartmentController {

    private final DepartmentService departmentService;

    @Operation(summary = "Create a new department", description = "Creates a new department within the user's institution. Requires SUPER_ADMIN or INSTITUTION_ADMIN roles.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Department successfully created", content = @Content(schema = @Schema(implementation = DepartmentResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Malformed request or validation error (e.g. missing fields)", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business validation error (e.g. duplicate name or code)", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'INSTITUTION_ADMIN')")
    public ResponseEntity<DepartmentResponseDTO> createDepartment(
            @Valid @RequestBody DepartmentCreateRequestDTO request,
            @AuthenticationPrincipal SecurityUser securityUser) {
        log.info("REST request to create department: {}", request.name());
        DepartmentResponseDTO response = departmentService.createDepartment(request, securityUser);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @Operation(summary = "Get all departments", description = "Retrieves a list of all departments in the current institution. Accessible to all authenticated users.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved list of departments")
    })
    @GetMapping
    public ResponseEntity<List<DepartmentResponseDTO>> getAllDepartments() {
        log.info("REST request to get all departments");
        List<DepartmentResponseDTO> response = departmentService.getAllDepartments();
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get department by ID", description = "Retrieves a specific department by its ID. Accessible to all authenticated users.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved department", content = @Content(schema = @Schema(implementation = DepartmentResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Department not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<DepartmentResponseDTO> getDepartmentById(@PathVariable UUID id) {
        log.info("REST request to get department: {}", id);
        DepartmentResponseDTO response = departmentService.getDepartmentById(id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update an existing department", description = "Updates department details. Requires SUPER_ADMIN or INSTITUTION_ADMIN roles.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Department successfully updated", content = @Content(schema = @Schema(implementation = DepartmentResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Malformed request or validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Access denied", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Department not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business validation error (e.g. duplicate name or code)", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'INSTITUTION_ADMIN')")
    public ResponseEntity<DepartmentResponseDTO> updateDepartment(
            @PathVariable UUID id,
            @Valid @RequestBody DepartmentUpdateRequestDTO request,
            @AuthenticationPrincipal SecurityUser securityUser) {
        log.info("REST request to update department: {}", id);
        DepartmentResponseDTO response = departmentService.updateDepartment(id, request, securityUser);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Delete a department", description = "Deletes a department if there are no linked users or dossiers. Requires SUPER_ADMIN or INSTITUTION_ADMIN roles.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Department successfully deleted"),
            @ApiResponse(responseCode = "403", description = "Access denied", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Department not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business validation error (e.g. linked entities exist)", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'INSTITUTION_ADMIN')")
    public ResponseEntity<Void> deleteDepartment(
            @PathVariable UUID id,
            @AuthenticationPrincipal SecurityUser securityUser) {
        log.info("REST request to delete department: {}", id);
        departmentService.deleteDepartment(id, securityUser);
        return ResponseEntity.noContent().build();
    }
}
