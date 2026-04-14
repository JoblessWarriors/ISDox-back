package com.isdox.back.dto.chat;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request body to send a new chat message")
public class ChatMessageRequestDTO {
    
    @NotBlank
    @Schema(description = "The prompt or message sent by the user", example = "Găsește toate autorizațiile din 2023 pentru strada Libertății")
    private String content;
}
