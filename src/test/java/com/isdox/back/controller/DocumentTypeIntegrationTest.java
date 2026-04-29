package com.isdox.back.controller;

import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.Department;
import com.isdox.back.domain.DocumentType;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.repository.DepartmentRepository;
import com.isdox.back.repository.DocumentTypeRepository;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.security.jwt.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DocumentTypeIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DocumentTypeRepository documentTypeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    private String operatorToken;
    private DocumentType testDocType;

    @BeforeEach
    void setUp() {
        setTenantId(testInstitution.getId());
        userRepository.deleteAll();
        documentTypeRepository.deleteAll();
        departmentRepository.deleteAll();

        Department testDepartment = Department.builder()
                .name("General Department")
                .code("GEN")
                .institutionId(testInstitution.getId())
                .build();
        testDepartment = departmentRepository.save(testDepartment);

        testDocType = DocumentType.builder()
                .name("ID_CARD")
                .retentionYears(10)
                .defaultDepartment(testDepartment)
                .institutionId(testInstitution.getId())
                .requiredAttachmentTypes(Set.of("BACK_SIDE"))
                .build();
        testDocType = documentTypeRepository.save(testDocType);

        User operatorUser = createTestUser(UserRole.OPERATOR, testInstitution.getId(), "operator@example.com");
        clearTenant();

        operatorToken = generateTokenForUser(operatorUser);
    }

    private User createTestUser(UserRole role, UUID institutionId, String email) {
        User user = User.builder()
                .email(email)
                .passwordHash("hashedpassword")
                .firstName("Test")
                .lastName(role.name())
                .identityType(IdentityType.CI)
                .identityNumber("ID-" + UUID.randomUUID())
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(institutionId)
                .roles(Set.of(role))
                .build();
        return userRepository.save(user);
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
        userRepository.deleteAll();
        documentTypeRepository.deleteAll();
        departmentRepository.deleteAll();
        clearTenant();
    }

    @Test
    void getAllDocumentTypes_asAuthenticated_shouldSucceed() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/document-types")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("ID_CARD"))
                .andExpect(jsonPath("$[0].retentionYears").value(10))
                .andExpect(jsonPath("$[0].requiredAttachmentTypes[0]").value("BACK_SIDE"));
    }

    @Test
    void getAllDocumentTypes_asUnauthenticated_shouldFailWith403() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/document-types"))
                .andExpect(status().isForbidden());
    }
}
