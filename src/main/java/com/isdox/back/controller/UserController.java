package com.isdox.back.controller;

import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.user.AvatarResponseDTO;
import com.isdox.back.dto.user.UserChangePasswordRequestDTO;
import com.isdox.back.dto.user.UserCreateRequestDTO;
import com.isdox.back.dto.user.UserResponseDTO;
import com.isdox.back.dto.user.UserUpdateRequestDTO;
import com.isdox.back.exception.ErrorResponse;
import com.isdox.back.repository.specification.UserSpecification;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "User Management", description = "Operations related to user profiles, roles, and avatars")
public class UserController {

    private final UserService userService;

    @Operation(summary = "Create a new User", description = "Creates a new user. Required roles: INSTITUTION_ADMIN or SUPER_ADMIN.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized access", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden - Not enough privileges", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<UserResponseDTO> createUser(
            @Valid @RequestBody UserCreateRequestDTO request,
            @AuthenticationPrincipal SecurityUser currentUser) {
        log.info("REST request to create user: {}", request.email());
        UserResponseDTO response = userService.createUser(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Change User Password", description = "Allows a user to change their password. A user can only change their own password.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Password changed successfully"),
            @ApiResponse(responseCode = "400", description = "Malformed request or validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized access", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden - Cannot change another user's password", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business validation error (e.g. incorrect old password, mismatch)", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PutMapping("/{id}/password")
    public ResponseEntity<Void> changePassword(
            @Parameter(description = "ID of the user") @PathVariable UUID id,
            @Valid @RequestBody UserChangePasswordRequestDTO request,
            @AuthenticationPrincipal SecurityUser currentUser) {
        log.info("REST request to change password for user: {}", id);
        userService.changePassword(id, request, currentUser);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get a single User by ID", description = "Retrieves user details. Access depends on the requester's role and institution.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized access", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDTO> getUserById(
            @Parameter(description = "ID of the user", example = "123e4567-e89b-12d3-a456-426614174000") @PathVariable UUID id,
            @AuthenticationPrincipal SecurityUser currentUser) {
        log.info("REST request to get user by id: {}", id);
        UserResponseDTO response = userService.getUserById(id, currentUser);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get all Users (Paginated & Filtered)", description = "Retrieves a paginated list of users. Supports filtering by various fields. Requires admin privileges.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Users retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized access", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Page<UserResponseDTO>> getAllUsers(
            @Parameter(description = "Filter by first name") @RequestParam(required = false) String firstName,
            @Parameter(description = "Filter by last name") @RequestParam(required = false) String lastName,
            @Parameter(description = "Filter by email") @RequestParam(required = false) String email,
            @Parameter(description = "Filter by active status") @RequestParam(required = false) Boolean isActive,
            @Parameter(description = "Filter by roles") @RequestParam(required = false) Set<UserRole> roles,
            @Parameter(description = "Filter by identity type") @RequestParam(required = false) IdentityType identityType,
            @Parameter(description = "Filter by institution ID") @RequestParam(required = false) UUID institutionId,
            @Parameter(description = "Filter by department ID") @RequestParam(required = false) UUID departmentId,
            @ParameterObject Pageable pageable,
            @AuthenticationPrincipal SecurityUser currentUser) {
        
        log.info("REST request to get all users with filters");
        UserSpecification spec = new UserSpecification(firstName, lastName, email, isActive, roles, identityType, institutionId, departmentId);
        Page<UserResponseDTO> response = userService.getAllUsers(spec, pageable, currentUser);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update a User", description = "Updates specific details of a user.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User updated successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized access", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden - Cannot update target user or specified fields", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PutMapping("/{id}")
    public ResponseEntity<UserResponseDTO> updateUser(
            @Parameter(description = "ID of the user to update") @PathVariable UUID id,
            @Valid @RequestBody UserUpdateRequestDTO request,
            @AuthenticationPrincipal SecurityUser currentUser) {
        log.info("REST request to update user: {}", id);
        UserResponseDTO response = userService.updateUser(id, request, currentUser);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Delete a User", description = "Soft-deletes a user. Required roles: INSTITUTION_ADMIN or SUPER_ADMIN.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "User deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized access", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> deleteUser(
            @Parameter(description = "ID of the user to delete") @PathVariable UUID id,
            @AuthenticationPrincipal SecurityUser currentUser) {
        log.info("REST request to delete user: {}", id);
        userService.deleteUser(id, currentUser);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Upload User Avatar", description = "Uploads an avatar image (JPEG, PNG, WebP) for the specified user and returns the public URL. Restricted to administrators.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Avatar successfully uploaded"),
            @ApiResponse(responseCode = "400", description = "Invalid file format or validation failure", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized access", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden - Only admins can update avatars", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business validation error", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Internal Server or Storage error", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping(value = "/{id}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<AvatarResponseDTO> uploadAvatar(
            @Parameter(description = "ID of the user", example = "123e4567-e89b-12d3-a456-426614174000") @PathVariable UUID id,
            @Parameter(description = "Avatar image file", content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE))
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal SecurityUser currentUser) {
        log.info("REST request to upload avatar for user: {}", id);
        AvatarResponseDTO response = userService.uploadAvatar(id, file, currentUser);
        return ResponseEntity.ok(response);
    }
}
