package com.isdox.back.service;

import com.isdox.back.clients.llm.LlmServiceClient;
import com.isdox.back.clients.llm.dto.LlmRagRequestDTO;
import com.isdox.back.clients.llm.dto.LlmRagResponseDTO;
import com.isdox.back.converter.DossierConverter;
import com.isdox.back.domain.ChatMessage;
import com.isdox.back.domain.ChatSession;
import com.isdox.back.domain.Document;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.dto.chat.ChatResponseDTO;
import com.isdox.back.dto.chat.ChatSessionResponseDTO;
import com.isdox.back.dto.dossier.DossierResponseDTO;
import com.isdox.back.repository.ChatMessageRepository;
import com.isdox.back.repository.ChatSessionRepository;
import com.isdox.back.repository.DocumentRepository;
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
    private final DocumentRepository documentRepository;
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
        
        String aiText;
        if (referencedDossiers.isEmpty()) {
            aiText = "I'm sorry, I couldn't find any documents related to your query.";
        } else {
            aiText = "I found the following documents that might be relevant to your query:";
        }

        saveAiMessage(session, aiText, referencedDossiers);

        return buildChatResponse(aiText, referencedDossiers);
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
                .query(content)
                .institutionId(user.getInstitutionId())
                .build();

        return llmServiceClient.askQuestion(aiRequest);
    }

    private List<Dossier> fetchReferencedDossiers(LlmRagResponseDTO aiResponse) {
        if (aiResponse.getResults() != null && !aiResponse.getResults().isEmpty()) {
            List<UUID> documentIds = aiResponse.getResults().stream()
                    .map(result -> UUID.fromString(result.getDocumentId()))
                    .distinct()
                    .toList();
            
            List<Document> documents = documentRepository.findAllById(documentIds);
            
            return documents.stream()
                    .map(Document::getDossier)
                    .distinct()
                    .toList();
        }
        return List.of();
    }

    private void saveAiMessage(ChatSession session, String aiText, List<Dossier> referencedDossiers) {
        List<UUID> dossierIds = referencedDossiers.stream()
                .map(Dossier::getId)
                .toList();
                
        ChatMessage aiMessage = ChatMessage.builder()
                .session(session)
                .isUserMessage(false)
                .content(aiText)
                .referencedDossierIds(dossierIds)
                .build();
        chatMessageRepository.save(aiMessage);
    }

    private ChatResponseDTO buildChatResponse(String aiText, List<Dossier> referencedDossiers) {
        List<DossierResponseDTO> dossierDTOs = referencedDossiers.stream()
                .map(DossierConverter::toDossierResponseDTO)
                .toList();

        return ChatResponseDTO.builder()
                .text(aiText)
                .referencedDossiers(dossierDTOs)
                .build();
    }
}
