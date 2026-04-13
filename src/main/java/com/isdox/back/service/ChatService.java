package com.isdox.back.service;

import com.isdox.back.clients.llm.LlmServiceClient;
import com.isdox.back.clients.llm.dto.LlmRagRequestDTO;
import com.isdox.back.clients.llm.dto.LlmRagResponseDTO;
import com.isdox.back.converter.DossierConverter;
import com.isdox.back.domain.ChatMessage;
import com.isdox.back.domain.ChatSession;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.dto.chat.ChatResponseDTO;
import com.isdox.back.dto.chat.ChatSessionResponseDTO;
import com.isdox.back.dto.dossier.DossierResponseDTO;
import com.isdox.back.repository.ChatMessageRepository;
import com.isdox.back.repository.ChatSessionRepository;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.service.validator.ChatSessionValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static com.isdox.back.converter.ChatSessionConverter.toChatSessionResponseDTO;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final LlmServiceClient llmServiceClient;
    private final DossierRepository dossierRepository;
    private final ChatSessionValidator chatSessionValidator;

    @Transactional
    public ChatSessionResponseDTO createSession(User user) {
        log.info("Creating new ChatSession for User: {}", user.getId());

        ChatSession session = ChatSession.builder()
                .user(user)
                .title("New Chat Session")
                .build();

        ChatSession savedSession = chatSessionRepository.save(session);
        
        return toChatSessionResponseDTO(savedSession);
    }

    @Transactional
    public ChatResponseDTO processMessage(UUID sessionId, String content, User user) {
        log.info("Processing chat message for Session {} and User {}", sessionId, user.getId());

        ChatSession session = chatSessionValidator.getAndValidateSessionOwnership(sessionId, user);
        
        saveUserMessage(session, content);
        
        LlmRagResponseDTO aiResponse = getAiResponse(content, user);
        
        List<Dossier> referencedDossiers = fetchReferencedDossiers(aiResponse);
        
        saveAiMessage(session, aiResponse);

        return buildChatResponse(aiResponse, referencedDossiers);
    }

    private void saveUserMessage(ChatSession session, String content) {
        ChatMessage userMessage = ChatMessage.builder()
                .session(session)
                .isUserMessage(true)
                .content(content)
                .build();
        chatMessageRepository.save(userMessage);
    }

    private LlmRagResponseDTO getAiResponse(String content, User user) {
        LlmRagRequestDTO aiRequest = LlmRagRequestDTO.builder()
                .prompt(content)
                .institutionId(user.getInstitutionId())
                .build();

        return llmServiceClient.askQuestion(aiRequest);
    }

    private List<Dossier> fetchReferencedDossiers(LlmRagResponseDTO aiResponse) {
        if (aiResponse.getReferencedDossierIds() != null && !aiResponse.getReferencedDossierIds().isEmpty()) {
            return dossierRepository.findAllById(aiResponse.getReferencedDossierIds());
        }
        return List.of();
    }

    private void saveAiMessage(ChatSession session, LlmRagResponseDTO aiResponse) {
        ChatMessage aiMessage = ChatMessage.builder()
                .session(session)
                .isUserMessage(false)
                .content(aiResponse.getText())
                .referencedDossierIds(aiResponse.getReferencedDossierIds())
                .build();
        chatMessageRepository.save(aiMessage);
    }

    private ChatResponseDTO buildChatResponse(LlmRagResponseDTO aiResponse, List<Dossier> referencedDossiers) {
        List<DossierResponseDTO> dossierDTOs = referencedDossiers.stream()
                .map(DossierConverter::toDossierResponseDTO)
                .toList();

        return ChatResponseDTO.builder()
                .text(aiResponse.getText())
                .referencedDossiers(dossierDTOs)
                .build();
    }
}
