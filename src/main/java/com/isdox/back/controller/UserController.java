package com.isdox.back.controller;

import com.isdox.back.dto.AvatarResponseDTO;
import com.isdox.back.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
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
public class UserController {

    private final UserService userService;

    @Operation(summary = "Upload User Avatar", description = "Uploads an avatar image (JPEG, PNG, WebP) for the specified user.")
    @PostMapping(value = "/{id}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated() and (authentication.principal.user.id == #id or hasAnyRole('INSTITUTION_ADMIN', 'SUPER_ADMIN'))")
    public ResponseEntity<AvatarResponseDTO> uploadAvatar(
            @Parameter(description = "ID of the user") @PathVariable UUID id,
            @Parameter(description = "Avatar image file", content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE)) 
            @RequestParam("file") MultipartFile file) {

        log.info("REST request to upload avatar for user: {}", id);
        AvatarResponseDTO response = userService.uploadAvatar(id, file);
        return ResponseEntity.ok(response);
    }
}


