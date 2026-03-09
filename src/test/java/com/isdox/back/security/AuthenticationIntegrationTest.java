package com.isdox.back.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.TokenRequest;
import com.isdox.back.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static com.isdox.back.security.TenantContext.SYSTEM_TENANT_ID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthenticationIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    void shouldReturnTokenOnValidCredentials() throws Exception {
        User user = User.builder()
                .email("test@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .firstName("John")
                .lastName("Doe")
                .identityType(IdentityType.CI)
                .identityNumber("1234567890123")
                .roles(Set.of(UserRole.OPERATOR))
                .institutionId(SYSTEM_TENANT_ID)
                .isActive(true)
                .build();
        userRepository.save(user);

        TokenRequest request = new TokenRequest("test@example.com", "password123");

        mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.expiresIn").exists());
    }

    @Test
    void shouldReturnUnauthorizedOnInvalidCredentials() throws Exception {
        User user = User.builder()
                .email("test@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .firstName("John")
                .lastName("Doe")
                .identityType(IdentityType.CI)
                .identityNumber("1234567890123")
                .roles(Set.of(UserRole.OPERATOR))
                .institutionId(SYSTEM_TENANT_ID)
                .isActive(true)
                .build();
        userRepository.save(user);

        TokenRequest request = new TokenRequest("test@example.com", "wrongpassword");

        mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnUnauthorizedOnInvalidToken() throws Exception {
        mockMvc.perform(get("/api/v1/any-protected-endpoint")
                        .header("Authorization", "Bearer invalid.token.value"))
                .andExpect(status().isUnauthorized());
    }
}
