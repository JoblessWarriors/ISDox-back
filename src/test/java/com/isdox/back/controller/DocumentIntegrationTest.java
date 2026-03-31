package com.isdox.back.controller;

import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;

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

class DocumentIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DossierRepository dossierRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private S3Client s3Client;

    private User operatorUser;
    private String operatorToken;
    private Dossier draftDossier;
    private Dossier registeredDossier;

    @BeforeEach
    void setUp() {
        // Ensure buckets exist for testing
        try {
            s3Client.createBucket(CreateBucketRequest.builder().bucket("isdox-documents").build());
        } catch (Exception ignored) {
            // Bucket might already exist
        }

        setTenantId(testInstitution.getId());
        documentRepository.deleteAll();
        dossierRepository.deleteAll();
        userRepository.deleteAll();

        operatorUser = User.builder()
                .email("operator.doc@example.com")
                .firstName("Test")
                .lastName("Operator")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-DOC-1")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.OPERATOR))
                .build();

        operatorUser = userRepository.save(operatorUser);

        draftDossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .institutionId(testInstitution.getId())
                .createdBy(operatorUser.getId())
                .createdAt(Instant.now())
                .build();
        draftDossier = dossierRepository.save(draftDossier);

        registeredDossier = Dossier.builder()
                .status(DossierStatus.REGISTERED)
                .institutionId(testInstitution.getId())
                .createdBy(operatorUser.getId())
                .createdAt(Instant.now())
                .build();
        registeredDossier = dossierRepository.save(registeredDossier);

        clearTenant();

        operatorToken = generateTokenForUser(operatorUser);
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
        documentRepository.deleteAll();
        dossierRepository.deleteAll();
        userRepository.deleteAll();
        clearTenant();
    }

    @Test
    void uploadDocument_shouldSucceedForImage() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test-image.jpg",
                MediaType.IMAGE_JPEG_VALUE,
                "dummy image content".getBytes()
        );

        mockMvc.perform(MockMvcRequestBuilders.multipart("/api/v1/dossiers/{dossierId}/documents", draftDossier.getId())
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalFilename").value("test-image.jpg"))
                .andExpect(jsonPath("$.role").value("REQUEST"))
                .andExpect(jsonPath("$.metadata[?(@.key=='nume')].value").value("HERBAI LILIANA - DANIELA"));
        
        setTenantId(testInstitution.getId());
        assertThat(documentRepository.findAll()).hasSize(1);
        clearTenant();
    }

    @Test
    void uploadDocument_shouldFailForUnsupportedExtension() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.exe",
                MediaType.APPLICATION_OCTET_STREAM_VALUE,
                "dummy content".getBytes()
        );

        mockMvc.perform(MockMvcRequestBuilders.multipart("/api/v1/dossiers/{dossierId}/documents", draftDossier.getId())
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Unsupported file format")));
    }

    @Test
    void uploadDocument_shouldFailForNonDraftDossier() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "dummy content".getBytes()
        );

        mockMvc.perform(MockMvcRequestBuilders.multipart("/api/v1/dossiers/{dossierId}/documents", registeredDossier.getId())
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("only be uploaded to DRAFT dossiers")));
    }
}
