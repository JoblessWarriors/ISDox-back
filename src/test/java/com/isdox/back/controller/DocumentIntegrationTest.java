package com.isdox.back.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.Document;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.DocumentRole;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.domain.enums.FraudRiskLevel;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.document.DocumentUpdateRequestDTO;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;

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

    @Autowired
    private ObjectMapper objectMapper;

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

    private byte[] createDummyJpeg() throws Exception {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", baos);
        return baos.toByteArray();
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
    void uploadDocument_shouldSucceedForImageAndGeneratePreview() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test-image.jpg",
                MediaType.IMAGE_JPEG_VALUE,
                createDummyJpeg()
        );

        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.multipart("/api/v1/dossiers/{dossierId}/documents", draftDossier.getId())
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalFilename").value("test-image.jpg"))
                .andExpect(jsonPath("$.role").value("REQUEST"))
                .andReturn();
                
        // Extract the generated Document ID from the response
        String responseBody = result.getResponse().getContentAsString();
        String documentIdStr = objectMapper.readTree(responseBody).get("id").asText();
        UUID documentId = UUID.fromString(documentIdStr);
        
        setTenantId(testInstitution.getId());
        assertThat(documentRepository.findAll()).hasSize(1);
        Document savedDoc = documentRepository.findById(documentId).orElseThrow();
        // Assert that the preview path was successfully generated and persisted
        assertThat(savedDoc.getFirstPagePreviewPath()).isNotNull();
        assertThat(savedDoc.getFirstPagePreviewPath()).contains("previews/");
        assertThat(savedDoc.getFirstPagePreviewPath()).endsWith("-preview.jpg");
        clearTenant();
        
        // Verify that the preview endpoint works and redirects for this new document
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/documents/{id}/preview", documentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isFound());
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
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Action not allowed. You cannot upload documents to a dossier in this state.")));
    }

    @Test
    void updateDocument_shouldSucceedForDraftDossier() throws Exception {
        setTenantId(testInstitution.getId());
        Document document = Document.builder()
                .dossier(draftDossier)
                .role(DocumentRole.REQUEST)
                .originalFilename("test.pdf")
                .storagePath("path/to/test.pdf")
                .uploader(operatorUser)
                .institutionId(testInstitution.getId())
                .build();
        document = documentRepository.save(document);
        clearTenant();

        DocumentUpdateRequestDTO requestDTO = new DocumentUpdateRequestDTO(
                document.getId(),
                DocumentRole.REQUEST,
                null,
                "test.pdf",
                "path/to/test.pdf",
                "extracted text updated",
                false,
                Collections.emptyList(),
                1,
                FraudRiskLevel.LOW,
                null,
                null
        );

        mockMvc.perform(MockMvcRequestBuilders.put("/api/v1/documents/{id}", document.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.originalFilename").value("test.pdf"))
                .andExpect(jsonPath("$.extractedText").value("extracted text updated"));

        setTenantId(testInstitution.getId());
        Document updated = documentRepository.findById(document.getId()).orElseThrow();
        assertThat(updated.getOriginalFilename()).isEqualTo("test.pdf");
        assertThat(updated.getExtractedText()).isEqualTo("extracted text updated");
        clearTenant();
    }

    @Test
    void updateDocument_shouldFailForNonDraftDossier() throws Exception {
        setTenantId(testInstitution.getId());
        Document document = Document.builder()
                .dossier(registeredDossier)
                .role(DocumentRole.REQUEST)
                .originalFilename("test.pdf")
                .storagePath("path/to/test.pdf")
                .uploader(operatorUser)
                .institutionId(testInstitution.getId())
                .build();
        document = documentRepository.save(document);
        clearTenant();

        DocumentUpdateRequestDTO requestDTO = new DocumentUpdateRequestDTO(
                document.getId(),
                DocumentRole.REQUEST,
                null,
                "updated.pdf",
                "path/to/test.pdf",
                "extracted text updated",
                false,
                Collections.emptyList(),
                1,
                FraudRiskLevel.LOW,
                null,
                null
        );

        mockMvc.perform(MockMvcRequestBuilders.put("/api/v1/documents/{id}", document.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Action not allowed. Dossier is not in DRAFT status.")));
    }

    @Test
    void deleteDocument_shouldSucceedForDraftDossier() throws Exception {
        setTenantId(testInstitution.getId());
        Document document = Document.builder()
                .dossier(draftDossier)
                .role(DocumentRole.REQUEST)
                .originalFilename("test.pdf")
                .storagePath("path/to/test.pdf")
                .uploader(operatorUser)
                .institutionId(testInstitution.getId())
                .build();
        document = documentRepository.save(document);
        clearTenant();

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/v1/documents/{id}", document.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isNoContent());

        setTenantId(testInstitution.getId());
        assertThat(documentRepository.findById(document.getId())).isEmpty();
        clearTenant();
    }

    @Test
    void deleteDocument_shouldFailForNonDraftDossier() throws Exception {
        setTenantId(testInstitution.getId());
        Document document = Document.builder()
                .dossier(registeredDossier)
                .role(DocumentRole.REQUEST)
                .originalFilename("test.pdf")
                .storagePath("path/to/test.pdf")
                .uploader(operatorUser)
                .institutionId(testInstitution.getId())
                .build();
        document = documentRepository.save(document);
        clearTenant();

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/v1/documents/{id}", document.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Action not allowed. Dossier is not in DRAFT status.")));
    }

    @Test
    void getDocumentPreview_shouldRedirectForExistingPreview() throws Exception {
        setTenantId(testInstitution.getId());
        Document document = Document.builder()
                .dossier(draftDossier)
                .role(DocumentRole.REQUEST)
                .originalFilename("test.pdf")
                .storagePath("path/to/test.pdf")
                .firstPagePreviewPath("previews/test-preview.jpg")
                .uploader(operatorUser)
                .institutionId(testInstitution.getId())
                .build();
        document = documentRepository.save(document);
        clearTenant();

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/documents/{id}/preview", document.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isFound());
    }

    @Test
    void getDocumentPreview_shouldFailWhenNoPreviewAvailable() throws Exception {
        setTenantId(testInstitution.getId());
        Document document = Document.builder()
                .dossier(draftDossier)
                .role(DocumentRole.REQUEST)
                .originalFilename("test.pdf")
                .storagePath("path/to/test.pdf")
                .firstPagePreviewPath(null)
                .uploader(operatorUser)
                .institutionId(testInstitution.getId())
                .build();
        document = documentRepository.save(document);
        clearTenant();

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/documents/{id}/preview", document.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Preview is not available for this document.")));
    }

    @Test
    void getDocumentFile_shouldRedirectForExistingDocument() throws Exception {
        setTenantId(testInstitution.getId());
        Document document = Document.builder()
                .dossier(draftDossier)
                .role(DocumentRole.REQUEST)
                .originalFilename("test.pdf")
                .storagePath("path/to/test.pdf")
                .uploader(operatorUser)
                .institutionId(testInstitution.getId())
                .build();
        document = documentRepository.save(document);
        clearTenant();

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/documents/{id}/file", document.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isFound());
    }

    @Test
    void getDocumentFile_shouldFailForNonExistentDocument() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/documents/{id}/file", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Document not found")));
    }
}
