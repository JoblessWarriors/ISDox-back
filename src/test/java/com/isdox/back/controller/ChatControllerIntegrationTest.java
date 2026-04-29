package com.isdox.back.controller;

import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.ChatSession;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.repository.ChatMessageRepository;
import com.isdox.back.repository.ChatSessionRepository;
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
                .andExpect(jsonPath("$.text").value("Acesta este un răspuns generat de AI pentru întrebarea ta. Conform procedurilor, dosarele de acest tip sunt păstrate pentru o perioadă determinată."))
                .andExpect(jsonPath("$.referencedDossiers").isArray());

        // Verify database state
        setTenantId(testInstitution.getId());
        var messages = chatMessageRepository.findAll();
        assertThat(messages).hasSize(2);
        assertThat(messages).anyMatch(m -> m.isUserMessage() && m.getContent().equals("Găsește toate autorizațiile din 2023"));
        assertThat(messages).anyMatch(m -> !m.isUserMessage() && m.getContent().startsWith("Acesta este un răspuns generat") && m.getReferencedDossierIds() != null && m.getReferencedDossierIds().size() == 2);
        clearTenant();
    }
}
