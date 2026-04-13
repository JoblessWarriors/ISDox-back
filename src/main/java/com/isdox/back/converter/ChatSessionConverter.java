package com.isdox.back.converter;

import com.isdox.back.domain.ChatSession;
import com.isdox.back.dto.chat.ChatSessionResponseDTO;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ChatSessionConverter {

    public static ChatSessionResponseDTO toChatSessionResponseDTO(ChatSession session) {
        if (session == null) {
            return null;
        }

        return ChatSessionResponseDTO.builder()
                .id(session.getId())
                .userId(session.getUser() != null ? session.getUser().getId() : null)
                .title(session.getTitle())
                .startedAt(session.getStartedAt())
                .build();
    }
}
