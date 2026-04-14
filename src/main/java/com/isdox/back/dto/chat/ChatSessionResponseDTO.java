package com.isdox.back.dto.chat;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Response containing chat session details")
public class ChatSessionResponseDTO {
    
    @Schema(description = "The unique identifier of the chat session")
    private UUID id;
    
    @Schema(description = "The ID of the user who started the session")
    private UUID userId;
    
    @Schema(description = "The auto-generated title of the session")
    private String title;
    
    @Schema(description = "When the session was started")
    private Instant startedAt;
}
