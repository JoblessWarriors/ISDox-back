package com.isdox.back.controller;

import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.ChatSession;
import com.isdox.back.domain.Document;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.repository.ChatMessageRepository;
import com.isdox.back.repository.ChatSessionRepository;
import com.isdox.back.repository.DocumentRepository;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.security.jwt.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.isdox.back.security.tenant.TenantContext.clearTenant;
import static com.isdox.back.security.tenant.TenantContext.setTenantId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChatControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatSessionRepository chatSessionRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private DossierRepository dossierRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User testUser;
    private String jwtToken;

    @BeforeEach
    void setUp() {
        setTenantId(testInstitution.getId());
        chatMessageRepository.deleteAll();
        chatSessionRepository.deleteAll();
        documentRepository.deleteAll();
        dossierRepository.deleteAll();
        userRepository.deleteAll();

        testUser = User.builder()
                .email("test.specialist@isdox.ro")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .firstName("Test")
                .lastName("Specialist")
                .identityType(IdentityType.CI)
                .identityNumber("ID-CHAT-1")
                .roles(Set.of(UserRole.SPECIALIST))
                .institutionId(testInstitution.getId())
                .isActive(true)
                .createdAt(Instant.now())
                .build();
        userRepository.save(testUser);

        jwtToken = generateTokenForUser(testUser);
        clearTenant();
    }

    private String generateTokenForUser(User user) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", user.getId());
        extraClaims.put("roles", user.getRoles());
        extraClaims.put("tenantId", user.getInstitutionId());

        SecurityUser securityUser = new SecurityUser(user, Collections.emptyList());
        return jwtService.generateToken(extraClaims, securityUser);
    }

    @AfterEach
    void tearDown() {
        setTenantId(testInstitution.getId());
        chatMessageRepository.deleteAll();
        chatSessionRepository.deleteAll();
        documentRepository.deleteAll();
        dossierRepository.deleteAll();
        userRepository.deleteAll();
        clearTenant();
    }

    @Test
    void shouldCreateSession() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/chat-sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.title").value("New Chat Session"));
    }

    @Test
    void shouldSendMessageAndReceiveAiResponse() throws Exception {
        setTenantId(testInstitution.getId());
        // Given
        Dossier dossier1 = Dossier.builder()
                .institutionId(testInstitution.getId())
                .status(com.isdox.back.domain.enums.DossierStatus.DRAFT)
                .build();
        dossierRepository.save(dossier1);

        Dossier dossier2 = Dossier.builder()
                .institutionId(testInstitution.getId())
                .status(com.isdox.back.domain.enums.DossierStatus.DRAFT)
                .build();
        dossierRepository.save(dossier2);

        Document doc1 = Document.builder()
                .dossier(dossier1)
                .originalFilename("doc1.pdf")
                .storagePath("docs/doc1.pdf")
                .role(com.isdox.back.domain.enums.DocumentRole.REQUEST)
                .uploader(testUser)
                .institutionId(testInstitution.getId())
                .build();
        doc1 = documentRepository.save(doc1);

        Document doc2 = Document.builder()
                .dossier(dossier2)
                .originalFilename("doc2.pdf")
                .storagePath("docs/doc2.pdf")
                .role(com.isdox.back.domain.enums.DocumentRole.REQUEST)
                .uploader(testUser)
                .institutionId(testInstitution.getId())
                .build();
        doc2 = documentRepository.save(doc2);

        com.github.tomakehurst.wiremock.client.WireMock.configureFor("localhost", 8089);
        com.github.tomakehurst.wiremock.client.WireMock.stubFor(com.github.tomakehurst.wiremock.client.WireMock.post(com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo("/search"))
                .willReturn(com.github.tomakehurst.wiremock.client.WireMock.okJson(String.format("""
                        {
                          "query": "Găsește toate autorizațiile din 2023",
                          "results": [
                            {
                              "document_id": "%s",
                              "chunk_index": 0,
                              "score": 0.95,
                              "preview": "Test chunk 1",
                              "metadata": {}
                            },
                            {
                              "document_id": "%s",
                              "chunk_index": 0,
                              "score": 0.88,
                              "preview": "Test chunk 2",
                              "metadata": {}
                            }
                          ],
                          "total": 2
                        }
                        """, doc1.getId(), doc2.getId()))));

        ChatSession session = ChatSession.builder()
                .user(testUser)
                .institutionId(testInstitution.getId())
                .title("New Chat Session")
                .build();
        chatSessionRepository.save(session);
        clearTenant();

        String jsonPayload = """
                {
                    "content": "Găsește toate autorizațiile din 2023"
                }
                """;

        // When
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/chat-sessions/{sessionId}/messages", session.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                // Then
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("I found the following documents that might be relevant to your query:"))
                .andExpect(jsonPath("$.referencedDossiers").isArray());

        // Verify database state
        setTenantId(testInstitution.getId());
        var messages = chatMessageRepository.findAll();
        assertThat(messages).hasSize(2);
        assertThat(messages).anyMatch(m -> m.isUserMessage() && m.getContent().equals("Găsește toate autorizațiile din 2023"));
        assertThat(messages).anyMatch(m -> !m.isUserMessage() && m.getContent().startsWith("I found the following documents") && m.getReferencedDossierIds() != null && m.getReferencedDossierIds().size() == 2);
        clearTenant();
    }
}
