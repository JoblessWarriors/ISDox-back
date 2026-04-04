package com.isdox.back.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.user.UserChangePasswordRequestDTO;
import com.isdox.back.dto.user.UserCreateRequestDTO;
import com.isdox.back.dto.user.UserUpdateRequestDTO;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.security.jwt.JwtService;
import com.isdox.back.security.SecurityUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.isdox.back.security.tenant.TenantContext.clearTenant;
import static com.isdox.back.security.tenant.TenantContext.setTenantId;
import static com.isdox.back.util.AppConstants.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private S3Client s3Client;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User testUser;
    private UUID adminUserId;
    private UUID superAdminUserId;
    private String jwtToken;
    private String adminToken;
    private String superAdminToken;

    @BeforeEach
    void setUp() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket("isdox-avatars").build());
        } catch (NoSuchBucketException e) {
            s3Client.createBucket(CreateBucketRequest.builder().bucket("isdox-avatars").build());
        }

        setTenantId(testInstitution.getId());
        userRepository.deleteAll();

        testUser = User.builder()
                .email("test.avatar@example.com")
                .firstName("Test")
                .lastName("Avatar")
                .passwordHash(passwordEncoder.encode("OldP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-12345678")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.OPERATOR))
                .build();

        testUser = userRepository.save(testUser);

        User adminUser = createTestUser(UserRole.INSTITUTION_ADMIN, testInstitution.getId(), "admin@example.com");
        adminUserId = adminUser.getId();

        User superAdminUser = createTestUser(UserRole.SUPER_ADMIN, testInstitution.getId(), "superadmin@example.com");
        superAdminUserId = superAdminUser.getId();

        clearTenant();

        jwtToken = generateTokenForUser(testUser);
        adminToken = generateTokenForUser(adminUser);
        superAdminToken = generateTokenForUser(superAdminUser);
    }

    private User createTestUser(UserRole role, UUID institutionId, String email) {
        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode("OldP@ss123!"))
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
        clearTenant();
    }

    // Avatar Tests
    private byte[] createValidJpeg() throws Exception {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", baos);
        return baos.toByteArray();
    }

    @Test
    void uploadAvatar_shouldReturn200AndAvatarUrl_whenAdminUploads() throws Exception {
        byte[] validJpeg = createValidJpeg();
        MockMultipartFile file = new MockMultipartFile("file", "avatar.jpg", "image/jpeg", validJpeg);

        mockMvc.perform(MockMvcRequestBuilders.multipart(HttpMethod.POST, "/api/v1/users/{id}/avatar", testUser.getId())
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImageUrl").exists());
    }

    @Test
    void uploadAvatar_shouldReturn200_whenOperatorUploadsSelf() throws Exception {
        byte[] validJpeg = createValidJpeg();
        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", validJpeg);

        mockMvc.perform(MockMvcRequestBuilders.multipart(HttpMethod.POST, "/api/v1/users/{id}/avatar", testUser.getId())
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImageUrl").exists());
    }

    @Test
    void uploadAvatar_shouldReturn403_whenOperatorUploadsForOtherUser() throws Exception {
        byte[] validJpeg = createValidJpeg();
        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", validJpeg);

        mockMvc.perform(MockMvcRequestBuilders.multipart(HttpMethod.POST, "/api/v1/users/{id}/avatar", adminUserId)
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isForbidden());
    }

    // CRUD Tests
    @Test
    void createUser_asInstitutionAdmin_shouldSucceed() throws Exception {
        UserCreateRequestDTO request = new UserCreateRequestDTO(
                "new.user@example.com", "New", "User",
                IdentityType.CI, "ID-999999", Set.of(UserRole.OPERATOR), null, null
        );

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("new.user@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void createUser_asOperator_shouldFailWith403() throws Exception {
        UserCreateRequestDTO request = new UserCreateRequestDTO(
                "new.user@example.com", "New", "User",
                IdentityType.CI, "ID-999999", Set.of(UserRole.OPERATOR), null, null
        );

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void getUserById_asOperator_ownProfile_shouldSucceed() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users/{id}", testUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(testUser.getEmail()));
    }

    @Test
    void getAllUsers_asInstitutionAdmin_shouldReturnPaginatedList() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/users?page=0&size=10")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page.totalElements").value(3));
    }

    @Test
    void updateUser_asOperator_ownProfile_shouldFailWith403() throws Exception {
        UserUpdateRequestDTO request = new UserUpdateRequestDTO(null, "Updated", "Name", null, null, null, null);

        mockMvc.perform(MockMvcRequestBuilders.put("/api/v1/users/{id}", testUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateUser_asInstitutionAdmin_shouldSucceed() throws Exception {
        UserUpdateRequestDTO request = new UserUpdateRequestDTO("new.email@example.com", "Updated", "Name", IdentityType.CI, "NEW-ID-123", Set.of(UserRole.REGISTRAR), null);

        mockMvc.perform(MockMvcRequestBuilders.put("/api/v1/users/{id}", testUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("new.email@example.com"))
                .andExpect(jsonPath("$.firstName").value("Updated"))
                .andExpect(jsonPath("$.identityNumber").value("NEW-ID-123"))
                .andExpect(jsonPath("$.roles").value(org.hamcrest.Matchers.contains("REGISTRAR")));
    }

    @Test
    void deleteUser_asInstitutionAdmin_shouldSucceedAndAnonymize() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.delete("/api/v1/users/{id}", testUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        setTenantId(testInstitution.getId());
        User deletedUser = userRepository.findById(testUser.getId()).orElseThrow();
        assertThat(deletedUser.isActive()).isFalse();
        assertThat(deletedUser.getAnonymizedAt()).isNotNull();
        assertThat(deletedUser.getEmail()).contains(DELETED_USER_EMAIL_DOMAIN);
        assertThat(deletedUser.getFirstName()).startsWith(ANONYMIZED_PREFIX);
        assertThat(deletedUser.getLastName()).isEqualTo(DELETED_VALUE);
        assertThat(deletedUser.getRoles()).isEmpty();
        clearTenant();
    }

    @Test
    void changePassword_shouldSucceed() throws Exception {
        UserChangePasswordRequestDTO request = new UserChangePasswordRequestDTO(
                "OldP@ss123!", "NewP@ssword123!", "NewP@ssword123!"
        );

        mockMvc.perform(MockMvcRequestBuilders.put("/api/v1/users/{id}/password", testUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        setTenantId(testInstitution.getId());
        User updatedUser = userRepository.findById(testUser.getId()).orElseThrow();
        assertThat(passwordEncoder.matches("NewP@ssword123!", updatedUser.getPasswordHash())).isTrue();
        clearTenant();
    }

    @Test
    void changePassword_shouldFailWith403_whenChangingAnotherUserPassword() throws Exception {
        UserChangePasswordRequestDTO request = new UserChangePasswordRequestDTO(
                "OldP@ss123!", "NewP@ssword123!", "NewP@ssword123!"
        );

        mockMvc.perform(MockMvcRequestBuilders.put("/api/v1/users/{id}/password", adminUserId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void changePassword_shouldFailWith422_whenOldPasswordIncorrect() throws Exception {
        UserChangePasswordRequestDTO request = new UserChangePasswordRequestDTO(
                "WrongP@ss123!", "NewP@ssword123!", "NewP@ssword123!"
        );

        mockMvc.perform(MockMvcRequestBuilders.put("/api/v1/users/{id}/password", testUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Incorrect old password."));
    }

    @Test
    void changePassword_shouldFailWith422_whenNewPasswordsDoNotMatch() throws Exception {
        UserChangePasswordRequestDTO request = new UserChangePasswordRequestDTO(
                "OldP@ss123!", "NewP@ssword123!", "DifferentP@ss123!"
        );

        mockMvc.perform(MockMvcRequestBuilders.put("/api/v1/users/{id}/password", testUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("New password and confirmed password do not match."));
    }

    @Test
    void changePassword_shouldFailWith400_whenNewPasswordIsWeak() throws Exception {
        UserChangePasswordRequestDTO request = new UserChangePasswordRequestDTO(
                "OldP@ss123!", "weakpw", "weakpw"
        );

        mockMvc.perform(MockMvcRequestBuilders.put("/api/v1/users/{id}/password", testUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
