package com.isdox.back.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record AvatarResponseDTO(
    @Schema(description = "Public URL of the uploaded avatar image", example = "http://localhost:9000/isdox-avatars/user-xyz.jpg")
    String profileImageUrl
) {}
