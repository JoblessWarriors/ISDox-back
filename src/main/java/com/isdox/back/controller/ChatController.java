package com.isdox.back.controller;

import com.isdox.back.dto.chat.ChatMessageRequestDTO;
import com.isdox.back.dto.chat.ChatResponseDTO;
import com.isdox.back.dto.chat.ChatSessionResponseDTO;
import com.isdox.back.exception.ErrorResponse;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.service.ChatService;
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
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/chat-sessions")
@RequiredArgsConstructor
@Tag(name = "Chat", description = "Virtual Assistant Doxi Chat API")
@Slf4j
public class ChatController {

    private final ChatService chatService;

    @PreAuthorize("isAuthenticated()")
    @PostMapping
    @Operation(summary = "Initialize Chat Session", description = "Creates a new chat session for the current user")
    @ApiResponse(responseCode = "201", description = "Chat session created successfully")
    public ResponseEntity<ChatSessionResponseDTO> createSession(@AuthenticationPrincipal SecurityUser currentUser) {
        ChatSessionResponseDTO response = chatService.createSession(currentUser.getUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{sessionId}/messages")
    @Operation(
            summary = "Send Chat Message",
            description = "Sends a prompt to the AI and receives text and referenced dossiers",
            responses = {
                    @ApiResponse(responseCode = "200", description = "AI Response successfully generated"),
                    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "403", description = "Not authorized to access this session", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "Chat session not found", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    public ResponseEntity<ChatResponseDTO> sendMessage(
            @PathVariable UUID sessionId,
            @Valid @RequestBody ChatMessageRequestDTO request,
            @AuthenticationPrincipal SecurityUser currentUser
    ) {
        ChatResponseDTO response = chatService.processMessage(sessionId, request.getContent(), currentUser.getUser());
        return ResponseEntity.ok(response);
    }
}
