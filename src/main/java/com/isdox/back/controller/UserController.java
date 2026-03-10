package com.isdox.back.controller;

import com.isdox.back.dto.AvatarResponseDTO;
import com.isdox.back.exception.ErrorResponse;
import com.isdox.back.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "User Management", description = "Operations related to user profiles, avatars, and configuration")
public class UserController {

    private final UserService userService;

    @Operation(summary = "Upload User Avatar", description = "Uploads an avatar image (JPEG, PNG, WebP) for the specified user and returns the public URL.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Avatar successfully uploaded"),
            @ApiResponse(responseCode = "400", description = "Invalid file format or validation failure", 
                         content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Unauthorized access", 
                         content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Forbidden - User is not allowed to update this avatar", 
                         content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "User not found", 
                         content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Internal Server or Storage error", 
                         content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping(value = "/{id}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated() and (authentication.principal.user.id == #id or hasAnyRole('INSTITUTION_ADMIN', 'SUPER_ADMIN'))")
    public ResponseEntity<AvatarResponseDTO> uploadAvatar(
            @Parameter(description = "ID of the user", example = "123e4567-e89b-12d3-a456-426614174000") @PathVariable UUID id,
            @Parameter(description = "Avatar image file", content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE)) 
            @RequestParam("file") MultipartFile file) {

        log.info("REST request to upload avatar for user: {}", id);
        AvatarResponseDTO response = userService.uploadAvatar(id, file);
        return ResponseEntity.ok(response);
    }
}


