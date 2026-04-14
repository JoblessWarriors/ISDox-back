package com.isdox.back.service.validator;

import com.isdox.back.domain.ChatSession;
import com.isdox.back.domain.User;
import com.isdox.back.exception.ResourceNotFoundException;
import com.isdox.back.exception.UnauthorizedActionException;
import com.isdox.back.repository.ChatSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ChatSessionValidator {

    private final ChatSessionRepository chatSessionRepository;

    public ChatSession getAndValidateSessionOwnership(UUID sessionId, User user) {
        ChatSession session = chatSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("ChatSession not found with ID: " + sessionId));

        if (!session.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedActionException("User is not authorized to send messages to this session");
        }
        
        return session;
    }
}
