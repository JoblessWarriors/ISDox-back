package com.isdox.back.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.Department;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.department.DepartmentCreateRequestDTO;
import com.isdox.back.dto.department.DepartmentUpdateRequestDTO;
import com.isdox.back.repository.DepartmentRepository;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.security.jwt.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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

class DepartmentIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    private Department testDepartment;
    private String operatorToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        setTenantId(testInstitution.getId());
        userRepository.deleteAll();
        departmentRepository.deleteAll();

        testDepartment = Department.builder()
                .name("IT Department")
                .code("IT-01")
                .description("Information Technology")
                .institutionId(testInstitution.getId())
                .build();
        testDepartment = departmentRepository.save(testDepartment);

        User operatorUser = createTestUser(UserRole.OPERATOR, testInstitution.getId(), "operator@example.com", Set.of(testDepartment));
        User adminUser = createTestUser(UserRole.INSTITUTION_ADMIN, testInstitution.getId(), "admin@example.com", Collections.emptySet());

        clearTenant();

        operatorToken = generateTokenForUser(operatorUser);
        adminToken = generateTokenForUser(adminUser);
    }

    private User createTestUser(UserRole role, UUID institutionId, String email, Set<Department> departments) {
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
                .departments(departments)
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
        departmentRepository.deleteAll();
        clearTenant();
    }

    @Test
    void createDepartment_asAdmin_shouldSucceed() throws Exception {
        DepartmentCreateRequestDTO request = new DepartmentCreateRequestDTO("HR Department", "HR-01", "Human Resources");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("HR Department"))
                .andExpect(jsonPath("$.code").value("HR-01"));
    }

    @Test
    void createDepartment_asOperator_shouldFailWith403() throws Exception {
        DepartmentCreateRequestDTO request = new DepartmentCreateRequestDTO("Finance", "FIN-1", "Finance Dept");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createDepartment_withDuplicateName_shouldFail() throws Exception {
        DepartmentCreateRequestDTO request = new DepartmentCreateRequestDTO("IT Department", "IT-02", "Duplicate Name");

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("A department with this name already exists in the institution."));
    }

    @Test
    void getAllDepartments_asAuthenticated_shouldSucceed() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("IT Department"));
    }

    @Test
    void getDepartmentById_asAuthenticated_shouldSucceed() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/departments/{id}", testDepartment.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("IT Department"));
    }

    @Test
    void updateDepartment_asAdmin_shouldSucceed() throws Exception {
        DepartmentUpdateRequestDTO request = new DepartmentUpdateRequestDTO("Updated IT", "IT-X", "Updated Desc");

        mockMvc.perform(MockMvcRequestBuilders.put("/api/v1/departments/{id}", testDepartment.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated IT"))
                .andExpect(jsonPath("$.code").value("IT-X"));
    }

    @Test
    void deleteDepartment_asAdmin_withNoLinkedEntities_shouldSucceed() throws Exception {
        setTenantId(testInstitution.getId());
        Department emptyDept = departmentRepository.save(Department.builder()
                .name("Empty Dept")
                .code("EMP")
                .institutionId(testInstitution.getId())
                .build());
        clearTenant();

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/v1/departments/{id}", emptyDept.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        setTenantId(testInstitution.getId());
        assertThat(departmentRepository.findById(emptyDept.getId())).isEmpty();
        clearTenant();
    }

    @Test
    void deleteDepartment_asAdmin_withLinkedUser_shouldFail() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.delete("/api/v1/departments/{id}", testDepartment.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Cannot delete department because it is assigned to one or more users."));
    }
}
