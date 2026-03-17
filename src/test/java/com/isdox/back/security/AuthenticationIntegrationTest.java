package com.isdox.back.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.auth.TokenRequest;
import com.isdox.back.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static com.isdox.back.security.tenant.TenantContext.*;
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
        setTenantId(testInstitution.getId());
        userRepository.deleteAll();
        clearTenant();
    }

    @AfterEach
    void tearDown() {
        setTenantId(testInstitution.getId());
        userRepository.deleteAll();
        clearTenant();
    }

    @Test
    void shouldReturnTokenOnValidCredentials() throws Exception {
        setTenantId(testInstitution.getId());
        User user = User.builder()
                .email("test@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .firstName("John")
                .lastName("Doe")
                .identityType(IdentityType.CI)
                .identityNumber("1234567890123")
                .roles(Set.of(UserRole.OPERATOR))
                .institutionId(testInstitution.getId())
                .isActive(true)
                .build();
        userRepository.save(user);
        clearTenant();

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
        setTenantId(testInstitution.getId());
        User user = User.builder()
                .email("test.invalid@example.com")
                .passwordHash(passwordEncoder.encode("password123"))
                .firstName("John")
                .lastName("Doe")
                .identityType(IdentityType.CI)
                .identityNumber("0987654321098")
                .roles(Set.of(UserRole.OPERATOR))
                .institutionId(testInstitution.getId())
                .isActive(true)
                .build();
        userRepository.save(user);
        clearTenant();

        TokenRequest request = new TokenRequest("test.invalid@example.com", "wrongpassword");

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
