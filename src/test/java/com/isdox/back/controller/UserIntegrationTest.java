package com.isdox.back.controller;

import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.security.JwtService;
import com.isdox.back.security.SecurityUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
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

import static com.isdox.back.security.TenantContext.clearTenant;
import static com.isdox.back.security.TenantContext.setTenantId;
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

    private User testUser;
    private String jwtToken;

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
                .passwordHash("hashedpassword")
                .identityType(IdentityType.CI)
                .identityNumber("ID-12345678")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .build();

        testUser = userRepository.save(testUser);

        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", testUser.getId());
        extraClaims.put("roles", testUser.getRoles() != null ? testUser.getRoles() : Set.of());
        extraClaims.put("tenantId", testUser.getInstitutionId());

        SecurityUser securityUser = new SecurityUser(testUser, Collections.emptyList());
        jwtToken = jwtService.generateToken(extraClaims, securityUser);

        clearTenant();
    }

    @AfterEach
    void tearDown() {
        setTenantId(testInstitution.getId());
        userRepository.deleteAll();
        clearTenant();
    }

    private byte[] createValidJpeg() throws Exception {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", baos);
        return baos.toByteArray();
    }

    @Test
    void uploadAvatar_shouldReturn200AndAvatarUrl_whenValidImageUploaded() throws Exception {
        byte[] validJpeg = createValidJpeg();
        MockMultipartFile file = new MockMultipartFile("file", "avatar.jpg", "image/jpeg", validJpeg);

        mockMvc.perform(MockMvcRequestBuilders.multipart(HttpMethod.POST, "/api/v1/users/{id}/avatar", testUser.getId())
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImageUrl").exists())
                .andExpect(jsonPath("$.profileImageUrl").value(org.hamcrest.Matchers.containsString("isdox-avatars/" + testUser.getId() + ".jpg")));

        setTenantId(testInstitution.getId());
        User updatedUser = userRepository.findById(testUser.getId()).orElseThrow();
        clearTenant();
        assertThat(updatedUser.getProfileImageUrl()).isNotNull();
        assertThat(updatedUser.getProfileImageUrl()).contains("isdox-avatars/" + testUser.getId() + ".jpg");
    }

    @Test
    void uploadAvatar_shouldReturn403_whenUserNotAuthenticated() throws Exception {
        byte[] validJpeg = createValidJpeg();
        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", validJpeg);

        mockMvc.perform(MockMvcRequestBuilders.multipart(HttpMethod.POST, "/api/v1/users/{id}/avatar", testUser.getId())
                        .file(file)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isForbidden());
    }

    @Test
    void uploadAvatar_shouldReturn403_whenUserTriesToUploadForAnotherUser() throws Exception {
        byte[] validJpeg = createValidJpeg();
        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", validJpeg);

        UUID anotherUserId = UUID.randomUUID();

        mockMvc.perform(MockMvcRequestBuilders.multipart(HttpMethod.POST, "/api/v1/users/{id}/avatar", anotherUserId)
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isForbidden());
    }

    @Test
    void uploadAvatar_shouldReturn400_whenFileIsMissing() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/users/{id}/avatar", testUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtToken)
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isBadRequest());
    }
}

