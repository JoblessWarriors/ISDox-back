package com.isdox.back.controller;

import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.Department;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.domain.RegistryEntry;
import com.isdox.back.domain.enums.DocumentRole;
import com.isdox.back.repository.DepartmentRepository;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.repository.RegistryEntryRepository;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.security.jwt.JwtService;
import com.isdox.back.service.StorageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import jakarta.mail.internet.MimeMessage;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.isdox.back.security.tenant.TenantContext.clearTenant;
import static com.isdox.back.security.tenant.TenantContext.setTenantId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DossierIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DossierRepository dossierRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private RegistryEntryRepository registryEntryRepository;

    @Autowired
    private StorageService storageService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private software.amazon.awssdk.services.s3.S3Client s3Client;

    private User operatorUser;
    private String operatorToken;

    @BeforeEach
    void setUp() {
        setTenantId(testInstitution.getId());
        dossierRepository.deleteAll();
        userRepository.deleteAll();
        departmentRepository.deleteAll();

        // Create S3 bucket for tests
        try {
            s3Client.createBucket(software.amazon.awssdk.services.s3.model.CreateBucketRequest.builder()
                    .bucket("isdox-documents")
                    .build());
        } catch (software.amazon.awssdk.services.s3.model.BucketAlreadyExistsException | software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException e) {
            // Ignore if exists
        }

        operatorUser = User.builder()
                .email("operator.dossier@example.com")
                .firstName("Test")
                .lastName("Operator")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-DOSSIER-1")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.OPERATOR))
                .build();

        operatorUser = userRepository.save(operatorUser);
        clearTenant();

        operatorToken = generateTokenForUser(operatorUser);

        // Mock mail message
        when(javaMailSender.createMimeMessage()).thenReturn(mock(MimeMessage.class));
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
        dossierRepository.deleteAll();
        userRepository.deleteAll();
        departmentRepository.deleteAll();
        clearTenant();
    }

    @Test
    void createDraftDossier_shouldSucceedAndReturnDraftStatus() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/dossiers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value(DossierStatus.DRAFT.name()))
                .andExpect(jsonPath("$.createdBy").value(operatorUser.getId().toString()));

        setTenantId(testInstitution.getId());
        assertThat(dossierRepository.findAll()).hasSize(1);
        Dossier savedDossier = dossierRepository.findAll().getFirst();
        assertThat(savedDossier.getStatus()).isEqualTo(DossierStatus.DRAFT);
        assertThat(savedDossier.getCreatedBy()).isEqualTo(operatorUser.getId());
        assertThat(savedDossier.getInstitutionId()).isEqualTo(testInstitution.getId());
        clearTenant();
    }

    @Test
    void getDossiers_shouldReturnPaginatedListAndSupportFiltering() throws Exception {
        // Create a test dossier
        setTenantId(testInstitution.getId());
        Dossier dossier1 = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossierRepository.save(dossier1);

        Dossier dossier2 = Dossier.builder()
                .status(DossierStatus.IN_WORK)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossierRepository.save(dossier2);
        clearTenant();

        // Get all without filters
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/dossiers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page.totalElements").value(2));

        // Get with status filter
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/dossiers")
                        .param("status", DossierStatus.DRAFT.name())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value(DossierStatus.DRAFT.name()));
                
        // Get with createdBy filter
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/dossiers")
                        .param("createdBy", operatorUser.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void getDossiers_shouldSupportMetadataFiltering() throws Exception {
        setTenantId(testInstitution.getId());
        Dossier dossier1 = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();

        com.isdox.back.domain.Document doc1 = com.isdox.back.domain.Document.builder()
                .originalFilename("id.pdf")
                .storagePath("path/to/id.pdf")
                .role(com.isdox.back.domain.enums.DocumentRole.EXTERNAL_ATTACHMENT)
                .uploader(operatorUser)
                .dossier(dossier1)
                .metadata(java.util.List.of(
                        new com.isdox.back.domain.DocumentMetadataField("cnp", "1234567890123", null),
                        new com.isdox.back.domain.DocumentMetadataField("name", "John Doe", null)
                ))
                .build();
        dossier1.getDocuments().add(doc1);
        dossierRepository.save(dossier1);

        Dossier dossier2 = Dossier.builder()
                .status(DossierStatus.IN_WORK)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();

        com.isdox.back.domain.Document doc2 = com.isdox.back.domain.Document.builder()
                .originalFilename("id2.pdf")
                .storagePath("path/to/id2.pdf")
                .role(com.isdox.back.domain.enums.DocumentRole.EXTERNAL_ATTACHMENT)
                .uploader(operatorUser)
                .dossier(dossier2)
                .metadata(java.util.List.of(
                        new com.isdox.back.domain.DocumentMetadataField("cnp", "9876543210987", null),
                        new com.isdox.back.domain.DocumentMetadataField("name", "Jane Smith", null)
                ))
                .build();
        dossier2.getDocuments().add(doc2);
        dossierRepository.save(dossier2);
        clearTenant();

        // Filter by CNP
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/dossiers")
                        .param("cnp", "1234567890123")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(dossier1.getId().toString()));

        // Filter by Name (Case-insensitive via regex flag in specification)
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/dossiers")
                        .param("name", "jane smith")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(dossier2.getId().toString()));

        // Filter by non-existent CNP
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/dossiers")
                        .param("cnp", "0000000000000")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void deleteDossier_shouldSucceedForDraftDossier() throws Exception {
        setTenantId(testInstitution.getId());
        Dossier dossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/v1/dossiers/{id}", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isNoContent());

        setTenantId(testInstitution.getId());
        assertThat(dossierRepository.findById(dossier.getId())).isEmpty();
        clearTenant();
    }

    @Test
    void deleteDossier_shouldFailForNonDraftDossier() throws Exception {
        setTenantId(testInstitution.getId());
        Dossier dossier = Dossier.builder()
                .status(DossierStatus.REGISTERED)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/v1/dossiers/{id}", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Action not allowed. Dossier is not in DRAFT status.")));
    }

    @Test
    void updateDossierStatus_shouldSucceedWhenDraftWithDocuments() throws Exception {
        setTenantId(testInstitution.getId());
        Dossier dossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();

        com.isdox.back.domain.Document document = com.isdox.back.domain.Document.builder()
                .originalFilename("test.pdf")
                .storagePath("path/to/test.pdf")
                .role(com.isdox.back.domain.enums.DocumentRole.EXTERNAL_ATTACHMENT)
                .uploader(operatorUser)
                .dossier(dossier)
                .build();
        dossier.getDocuments().add(document);

        dossier = dossierRepository.save(dossier);
        clearTenant();

        String payload = "{\"status\": \"UNREGISTERED\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/{id}/status", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNREGISTERED"));

        setTenantId(testInstitution.getId());
        Dossier updated = dossierRepository.findById(dossier.getId()).get();
        assertThat(updated.getStatus()).isEqualTo(DossierStatus.UNREGISTERED);
        clearTenant();
    }

    @Test
    void updateDossierStatus_shouldFailWhenDraftWithoutDocuments() throws Exception {
        setTenantId(testInstitution.getId());
        Dossier dossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        String payload = "{\"status\": \"UNREGISTERED\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/{id}/status", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Action not allowed. Dossier must have at least one document attached.")));
    }

    @Test
    void updateDossierStatus_shouldReturn400ForInvalidStatusEnum() throws Exception {
        setTenantId(testInstitution.getId());
        Dossier dossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        String payload = "{\"status\": \"INVALID_STATUS\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/{id}/status", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Malformed JSON request or invalid field value")));
    }

    @Test
    void updateDossierStatus_shouldFailForInvalidStatusTransition() throws Exception {
        setTenantId(testInstitution.getId());
        Dossier dossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        String payload = "{\"status\": \"REGISTERED\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/{id}/status", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Invalid status transition. Can only transition to UNREGISTERED, IN_WORK or SOLVED.")));
    }

    @Test
    void getDossierDocumentPreviews_shouldReturnMapOfDocumentIdsToPresignedUrls() throws Exception {
        setTenantId(testInstitution.getId());
        Dossier dossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();

        com.isdox.back.domain.Document docWithPreview = com.isdox.back.domain.Document.builder()
                .originalFilename("test1.pdf")
                .storagePath("path/to/test1.pdf")
                .firstPagePreviewPath("previews/test1-preview.jpg")
                .role(com.isdox.back.domain.enums.DocumentRole.EXTERNAL_ATTACHMENT)
                .uploader(operatorUser)
                .dossier(dossier)
                .build();
        
        com.isdox.back.domain.Document docWithoutPreview = com.isdox.back.domain.Document.builder()
                .originalFilename("test2.docx")
                .storagePath("path/to/test2.docx")
                .role(com.isdox.back.domain.enums.DocumentRole.EXTERNAL_ATTACHMENT)
                .uploader(operatorUser)
                .dossier(dossier)
                .build();

        dossier.getDocuments().add(docWithPreview);
        dossier.getDocuments().add(docWithoutPreview);

        dossier = dossierRepository.save(dossier);
        clearTenant();

        String docWithPreviewId = dossier.getDocuments().stream()
                .filter(d -> d.getOriginalFilename().equals("test1.pdf"))
                .findFirst().get().getId().toString();

        String docWithoutPreviewId = dossier.getDocuments().stream()
                .filter(d -> d.getOriginalFilename().equals("test2.docx"))
                .findFirst().get().getId().toString();

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/dossiers/{id}/document-previews", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.['" + docWithPreviewId + "']").exists())
                .andExpect(jsonPath("$.['" + docWithPreviewId + "']").value(org.hamcrest.Matchers.containsString("previews/test1-preview.jpg")))
                .andExpect(jsonPath("$.['" + docWithPreviewId + "']").value(org.hamcrest.Matchers.containsString("X-Amz-Signature")))   
                .andExpect(jsonPath("$.['" + docWithoutPreviewId + "']").doesNotExist());
    }

    @Test
    void getDossierDocumentPreviews_shouldReturn404WhenDossierDoesNotExist() throws Exception {
        UUID nonExistentDossierId = UUID.randomUUID();
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/dossiers/{id}/document-previews", nonExistentDossierId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Dossier not found")));
    }

    @Test
    void getDossierDocumentUrls_shouldReturnMapOfDocumentIdsToPresignedUrls() throws Exception {
        setTenantId(testInstitution.getId());
        Dossier dossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();

        com.isdox.back.domain.Document docWithStoragePath = com.isdox.back.domain.Document.builder()
                .originalFilename("test1.pdf")
                .storagePath("path/to/test1.pdf")
                .role(com.isdox.back.domain.enums.DocumentRole.EXTERNAL_ATTACHMENT)
                .uploader(operatorUser)
                .dossier(dossier)
                .build();

        dossier.getDocuments().add(docWithStoragePath);

        dossier = dossierRepository.save(dossier);
        clearTenant();

        String docWithStoragePathId = dossier.getDocuments().stream()
                .filter(d -> d.getOriginalFilename().equals("test1.pdf"))
                .findFirst().get().getId().toString();

        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/dossiers/{id}/document-urls", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.['" + docWithStoragePathId + "']").exists())
                .andExpect(jsonPath("$.['" + docWithStoragePathId + "']").value(org.hamcrest.Matchers.containsString("path/to/test1.pdf")))
                .andExpect(jsonPath("$.['" + docWithStoragePathId + "']").value(org.hamcrest.Matchers.containsString("X-Amz-Signature")));
    }

    @Test
    void getDossierDocumentUrls_shouldReturn404WhenDossierDoesNotExist() throws Exception {
        UUID nonExistentDossierId = UUID.randomUUID();
        mockMvc.perform(MockMvcRequestBuilders.get("/api/v1/dossiers/{id}/document-urls", nonExistentDossierId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Dossier not found")));
    }

    @Test
    void updateDossierStatus_toInWork_shouldSucceedWhenRegisteredAndSpecialistInSameDepartment() throws Exception {
        setTenantId(testInstitution.getId());
        Department department = Department.builder().name("IT").code("IT-01").institutionId(testInstitution.getId()).build();
        department = departmentRepository.save(department);

        User specialistUser = User.builder()
                .email("specialist@example.com")
                .firstName("Spec")
                .lastName("Ialist")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-SPEC-1")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.SPECIALIST))
                .departments(Set.of(department))
                .build();
        specialistUser = userRepository.save(specialistUser);

        Dossier dossier = Dossier.builder()
                .status(DossierStatus.REGISTERED)
                .department(department)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        String specialistToken = generateTokenForUser(specialistUser);
        String payload = "{\"status\": \"IN_WORK\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/{id}/status", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_WORK"));

        setTenantId(testInstitution.getId());
        Dossier updated = dossierRepository.findById(dossier.getId()).get();
        assertThat(updated.getStatus()).isEqualTo(DossierStatus.IN_WORK);
        assertThat(updated.getAssignedSpecialist().getId()).isEqualTo(specialistUser.getId());
        clearTenant();
    }

    @Test
    void updateDossierStatus_toInWork_shouldFailWhenNotSpecialist() throws Exception {
        setTenantId(testInstitution.getId());
        Dossier dossier = Dossier.builder()
                .status(DossierStatus.REGISTERED)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        String payload = "{\"status\": \"IN_WORK\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/{id}/status", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("User must have SPECIALIST role")));
    }

    @Test
    void updateDossierStatus_toInWork_shouldFailWhenNotInSameDepartment() throws Exception {
        setTenantId(testInstitution.getId());
        Department department1 = Department.builder().name("IT").code("IT-01").institutionId(testInstitution.getId()).build();
        department1 = departmentRepository.save(department1);

        Department department2 = Department.builder().name("HR").code("HR-01").institutionId(testInstitution.getId()).build();
        department2 = departmentRepository.save(department2);

        User specialistUser = User.builder()
                .email("specialist2@example.com")
                .firstName("Spec")
                .lastName("Ialist")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-SPEC-2")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.SPECIALIST))
                .departments(Set.of(department1))
                .build();
        specialistUser = userRepository.save(specialistUser);

        Dossier dossier = Dossier.builder()
                .status(DossierStatus.REGISTERED)
                .department(department2)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        String specialistToken = generateTokenForUser(specialistUser);
        String payload = "{\"status\": \"IN_WORK\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/{id}/status", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("User must be in the same department")));
    }

    @Test
    void updateDossierStatus_toInWork_shouldFailWhenDossierNotRegistered() throws Exception {
        setTenantId(testInstitution.getId());
        User specialistUser = User.builder()
                .email("specialist3@example.com")
                .firstName("Spec")
                .lastName("Ialist")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-SPEC-3")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.SPECIALIST))
                .build();
        specialistUser = userRepository.save(specialistUser);

        Dossier dossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        String specialistToken = generateTokenForUser(specialistUser);
        String payload = "{\"status\": \"IN_WORK\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/{id}/status", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Invalid status transition. Can only transition to IN_WORK from REGISTERED.")));
    }

    @Test
    void updateDossierStatus_toInWork_shouldFailWhenAlreadyAssignedToAnother() throws Exception {
        setTenantId(testInstitution.getId());
        
        Department department = Department.builder().name("IT").code("IT-01").institutionId(testInstitution.getId()).build();
        department = departmentRepository.save(department);
        
        User specialistUser1 = User.builder()
                .email("specialist4@example.com")
                .firstName("Spec")
                .lastName("Ialist")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-SPEC-4")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.SPECIALIST))
                .departments(Set.of(department))
                .build();
        specialistUser1 = userRepository.save(specialistUser1);

        User specialistUser2 = User.builder()
                .email("specialist5@example.com")
                .firstName("Spec")
                .lastName("Ialist")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-SPEC-5")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.SPECIALIST))
                .departments(Set.of(department))
                .build();
        specialistUser2 = userRepository.save(specialistUser2);

        Dossier dossier = Dossier.builder()
                .status(DossierStatus.REGISTERED)
                .department(department)
                .assignedSpecialist(specialistUser1)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        String specialistToken2 = generateTokenForUser(specialistUser2);
        String payload = "{\"status\": \"IN_WORK\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/{id}/status", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Dossier is already assigned to another specialist.")));
    }

    @Test
    void updateDossierStatus_toSolved_shouldSucceedWhenSpecialistAndHasResponse() throws Exception {
        setTenantId(testInstitution.getId());
        
        User specialistUser = User.builder()
                .email("specialist6@example.com")
                .firstName("Spec")
                .lastName("Ialist")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-SPEC-6")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.SPECIALIST))
                .build();
        specialistUser = userRepository.save(specialistUser);

        Dossier dossier = Dossier.builder()
                .status(DossierStatus.IN_WORK)
                .assignedSpecialist(specialistUser)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();

        com.isdox.back.domain.Document responseDoc = com.isdox.back.domain.Document.builder()
                .originalFilename("response.pdf")
                .storagePath("path/to/response.pdf")
                .role(DocumentRole.RESPONSE)
                .uploader(specialistUser)
                .dossier(dossier)
                .build();
        
        com.isdox.back.domain.Document requestDoc = com.isdox.back.domain.Document.builder()
                .originalFilename("request.pdf")
                .storagePath("path/to/request.pdf")
                .role(DocumentRole.REQUEST)
                .uploader(operatorUser)
                .dossier(dossier)
                .metadata(java.util.List.of(new com.isdox.back.domain.DocumentMetadataField("nume", "Citizen Name", null)))
                .build();

        dossier.getDocuments().add(responseDoc);
        dossier.getDocuments().add(requestDoc);
        dossier = dossierRepository.save(dossier);

        RegistryEntry registryEntry = RegistryEntry.builder()
                .dossier(dossier)
                .registrationNumber(100L)
                .registrationYear(2026)
                .registrationDate(LocalDate.now())
                .registeredBy(operatorUser)
                .sender("Initial Sender")
                .summary("Initial Summary")
                .build();
        registryEntryRepository.save(registryEntry);
        clearTenant();

        String specialistToken = generateTokenForUser(specialistUser);
        String payload = "{\"status\": \"SOLVED\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/{id}/status", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SOLVED"));

        setTenantId(testInstitution.getId());
        Dossier updated = dossierRepository.findById(dossier.getId()).get();
        assertThat(updated.getStatus()).isEqualTo(DossierStatus.SOLVED);
        assertThat(updated.getRegistryEntry().getDispatchDate()).isEqualTo(LocalDate.now());
        assertThat(updated.getRegistryEntry().getRecipient()).isEqualTo("Citizen Name");
        clearTenant();
    }

    @Test
    void updateDossierStatus_toSolved_shouldFailWhenNoResponseDocument() throws Exception {
        setTenantId(testInstitution.getId());
        
        User specialistUser = User.builder()
                .email("specialist7@example.com")
                .firstName("Spec")
                .lastName("Ialist")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-SPEC-7")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.SPECIALIST))
                .build();
        specialistUser = userRepository.save(specialistUser);

        Dossier dossier = Dossier.builder()
                .status(DossierStatus.IN_WORK)
                .assignedSpecialist(specialistUser)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        String specialistToken = generateTokenForUser(specialistUser);
        String payload = "{\"status\": \"SOLVED\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/{id}/status", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Cannot transition to SOLVED without at least one RESPONSE document attached.")));
    }

    @Test
    void dispatchResponseEmail_shouldSucceedWhenAuthorizedAndResponseExists() throws Exception {
        setTenantId(testInstitution.getId());
        
        User specialistUser = User.builder()
                .email("specialist8@example.com")
                .firstName("Spec")
                .lastName("Ialist")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-SPEC-8")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.SPECIALIST))
                .build();
        specialistUser = userRepository.save(specialistUser);

        Dossier dossier = Dossier.builder()
                .status(DossierStatus.SOLVED)
                .assignedSpecialist(specialistUser)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();

        com.isdox.back.domain.Document responseDoc = com.isdox.back.domain.Document.builder()
                .originalFilename("response.pdf")
                .storagePath("path/to/response.pdf")
                .role(DocumentRole.RESPONSE)
                .uploader(specialistUser)
                .dossier(dossier)
                .build();
        
        dossier.getDocuments().add(responseDoc);
        dossier = dossierRepository.save(dossier);
        clearTenant();

        // Prepare dummy file in MinIO
        storageService.uploadDocumentPreview("path/to/response.pdf", "dummy content".getBytes(), "application/pdf");

        String specialistToken = generateTokenForUser(specialistUser);
        String payload = "{\"recipient\": \"citizen@example.com\", \"subject\": \"Response Subject\", \"body\": \"Email body\"}";

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/dossiers/{id}/emails", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNoContent());

        verify(javaMailSender, timeout(5000)).send(ArgumentMatchers.any(jakarta.mail.internet.MimeMessage.class));
    }

    @Test
    void dispatchResponseEmail_shouldFailWhenNotSolved() throws Exception {
        setTenantId(testInstitution.getId());

        User specialistUser = User.builder()
                .email("specialist9@example.com")
                .firstName("Spec")
                .lastName("Ialist")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-SPEC-9")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.SPECIALIST))
                .build();
        specialistUser = userRepository.save(specialistUser);

        Dossier dossier = Dossier.builder()
                .status(DossierStatus.IN_WORK)
                .assignedSpecialist(specialistUser)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        String specialistToken = generateTokenForUser(specialistUser);
        String payload = "{\"recipient\": \"citizen@example.com\", \"subject\": \"Response Subject\", \"body\": \"Email body\"}";

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/dossiers/{id}/emails", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + specialistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Emails can only be dispatched for SOLVED dossiers.")));
    }

    @Test
    void dispatchResponseEmail_shouldFailWhenNotAssignedSpecialist() throws Exception {
        setTenantId(testInstitution.getId());

        User specialistUser = User.builder()
                .email("specialist10@example.com")
                .firstName("Spec")
                .lastName("Ialist")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-SPEC-10")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.SPECIALIST))
                .build();
        specialistUser = userRepository.save(specialistUser);

        User otherUser = User.builder()
                .email("specialist11@example.com")
                .firstName("Other")
                .lastName("User")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-SPEC-11")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.SPECIALIST))
                .build();
        otherUser = userRepository.save(otherUser);

        Dossier dossier = Dossier.builder()
                .status(DossierStatus.SOLVED)
                .assignedSpecialist(specialistUser)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .institutionId(testInstitution.getId())
                .build();
        dossier = dossierRepository.save(dossier);
        clearTenant();

        String otherUserToken = generateTokenForUser(otherUser);
        String payload = "{\"recipient\": \"citizen@example.com\", \"subject\": \"Response Subject\", \"body\": \"Email body\"}";

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/dossiers/{id}/emails", dossier.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherUserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Only the assigned specialist can dispatch the response email.")));
    }

    @Test
    void bulkUpdateDossierStatus_toArchived_shouldSucceedForArchivist() throws Exception {
        setTenantId(testInstitution.getId());

        Department department = Department.builder().name("IT").code("IT-01").institutionId(testInstitution.getId()).build();
        department = departmentRepository.save(department);

        Dossier dossier = Dossier.builder()
                .status(DossierStatus.SOLVED)
                .institutionId(testInstitution.getId())
                .department(department)
                .createdAt(Instant.now())
                .createdBy(operatorUser.getId())
                .build();
        dossier = dossierRepository.save(dossier);

        User archivistUser = User.builder()
                .email("archivist@example.com")
                .firstName("Archi")
                .lastName("Vist")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .roles(Set.of(UserRole.ARCHIVIST))
                .identityType(IdentityType.CI)
                .identityNumber("ARCH-123")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .build();
        archivistUser = userRepository.save(archivistUser);
        clearTenant();

        String archivistToken = generateTokenForUser(archivistUser);

        String payload = "{\"dossierIds\": [\"" + dossier.getId() + "\"], \"status\": \"ARCHIVED\"}";

        mockMvc.perform(MockMvcRequestBuilders.patch("/api/v1/dossiers/bulk/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + archivistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Content-Type", "application/pdf"));

        setTenantId(testInstitution.getId());
        Dossier updatedDossier = dossierRepository.findById(dossier.getId()).orElseThrow();
        assertThat(updatedDossier.getStatus()).isEqualTo(DossierStatus.ARCHIVED);
    }
}

