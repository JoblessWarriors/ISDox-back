package com.isdox.back.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.Department;
import com.isdox.back.domain.Document;
import com.isdox.back.domain.DocumentMetadataField;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.DocumentRole;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.domain.enums.FraudRiskLevel;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.registry.RegistryEntryRequestDTO;
import com.isdox.back.repository.DepartmentRepository;
import com.isdox.back.repository.DocumentRepository;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.repository.RegistryEntryRepository;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static com.isdox.back.security.tenant.TenantContext.clearTenant;
import static com.isdox.back.security.tenant.TenantContext.setTenantId;
import static com.isdox.back.util.AppConstants.META_KEY_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RegistryEntryIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DossierRepository dossierRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private RegistryEntryRepository registryEntryRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private User registrarUser;
    private User operatorUser;
    private String registrarToken;
    private String operatorToken;
    private Department testDepartment;
    private Dossier unregisteredDossier;

    @BeforeEach
    void setUp() {
        setTenantId(testInstitution.getId());
        registryEntryRepository.deleteAll();
        documentRepository.deleteAll();
        dossierRepository.deleteAll();
        userRepository.deleteAll();
        departmentRepository.deleteAll();

        registrarUser = User.builder()
                .email("registrar@example.com")
                .firstName("Test")
                .lastName("Registrar")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-REG-1")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.REGISTRAR))
                .build();
        registrarUser = userRepository.save(registrarUser);

        operatorUser = User.builder()
                .email("operator@example.com")
                .firstName("Test")
                .lastName("Operator")
                .passwordHash(passwordEncoder.encode("TestP@ss123!"))
                .identityType(IdentityType.CI)
                .identityNumber("ID-OP-1")
                .isActive(true)
                .createdAt(Instant.now())
                .institutionId(testInstitution.getId())
                .roles(Set.of(UserRole.OPERATOR))
                .build();
        operatorUser = userRepository.save(operatorUser);

        testDepartment = Department.builder()
                .name("Urbanism")
                .code("URB")
                .description("Department of Urbanism")
                .build();
        testDepartment = departmentRepository.save(testDepartment);

        unregisteredDossier = Dossier.builder()
                .status(DossierStatus.UNREGISTERED)
                .institutionId(testInstitution.getId())
                .createdBy(operatorUser.getId())
                .createdAt(Instant.now())
                .build();
        unregisteredDossier = dossierRepository.save(unregisteredDossier);

        List<DocumentMetadataField> metadata = new ArrayList<>();
        metadata.add(new DocumentMetadataField(META_KEY_NAME, "John Doe", Collections.emptyList()));

        Document requestDocument = Document.builder()
                .dossier(unregisteredDossier)
                .role(DocumentRole.REQUEST)
                .originalFilename("request.pdf")
                .storagePath("path/to/request.pdf")
                .extractedText("This is a request for a permit.")
                .metadata(metadata)
                .uploader(operatorUser)
                .institutionId(testInstitution.getId())
                .build();
        documentRepository.save(requestDocument);

        clearTenant();

        registrarToken = generateTokenForUser(registrarUser);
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
        registryEntryRepository.deleteAll();
        documentRepository.deleteAll();
        dossierRepository.deleteAll();
        userRepository.deleteAll();
        departmentRepository.deleteAll();
        clearTenant();
    }

    @Test
    void createRegistryEntry_shouldSucceedForValidUnregisteredDossier() throws Exception {
        RegistryEntryRequestDTO requestDTO = new RegistryEntryRequestDTO(unregisteredDossier.getId(), testDepartment.getId());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/registry-entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + registrarToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.registrationNumber").value(1))
                .andExpect(jsonPath("$.sender").value("John Doe"))
                .andExpect(jsonPath("$.summary").value("This is a request for a permit."));

        setTenantId(testInstitution.getId());
        assertThat(registryEntryRepository.findAll()).hasSize(1);
        Dossier updatedDossier = dossierRepository.findById(unregisteredDossier.getId()).orElseThrow();
        assertThat(updatedDossier.getStatus()).isEqualTo(DossierStatus.REGISTERED);
        assertThat(updatedDossier.getDepartment().getId()).isEqualTo(testDepartment.getId());
        assertThat(updatedDossier.getRegistryEntry()).isNotNull();
        clearTenant();
    }

    @Test
    void createRegistryEntry_shouldFailIfUserIsNotRegistrar() throws Exception {
        RegistryEntryRequestDTO requestDTO = new RegistryEntryRequestDTO(unregisteredDossier.getId(), testDepartment.getId());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/registry-entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + operatorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void createRegistryEntry_shouldFailIfDossierIsNotUnregistered() throws Exception {
        setTenantId(testInstitution.getId());
        Dossier draftDossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .institutionId(testInstitution.getId())
                .createdBy(operatorUser.getId())
                .createdAt(Instant.now())
                .build();
        draftDossier = dossierRepository.save(draftDossier);
        clearTenant();

        RegistryEntryRequestDTO requestDTO = new RegistryEntryRequestDTO(draftDossier.getId(), testDepartment.getId());

        mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/registry-entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + registrarToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Dossier must be in UNREGISTERED status")));
    }

    @Test
    void createRegistryEntry_concurrentRequests_shouldAssignUniqueSequentialNumbers() throws Exception {
        int numberOfRequests = 5;
        CountDownLatch latch = new CountDownLatch(1);
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfRequests);
        AtomicInteger successCount = new AtomicInteger(0);

        setTenantId(testInstitution.getId());
        // Create 5 different dossiers to be registered concurrently
        List<UUID> dossierIds = new ArrayList<>();
        for (int i = 0; i < numberOfRequests; i++) {
            Dossier d = Dossier.builder()
                    .status(DossierStatus.UNREGISTERED)
                    .institutionId(testInstitution.getId())
                    .createdBy(operatorUser.getId())
                    .createdAt(Instant.now())
                    .build();
            d = dossierRepository.save(d);

            List<DocumentMetadataField> metadata = new ArrayList<>();
            metadata.add(new DocumentMetadataField(META_KEY_NAME, "Sender " + i, Collections.emptyList()));

            Document doc = Document.builder()
                    .dossier(d)
                    .role(DocumentRole.REQUEST)
                    .originalFilename("request.pdf")
                    .storagePath("path/to/request.pdf")
                    .extractedText("Summary " + i)
                    .metadata(metadata)
                    .uploader(operatorUser)
                    .institutionId(testInstitution.getId())
                    .build();
            documentRepository.save(doc);
            dossierIds.add(d.getId());
        }
        clearTenant();

        for (int i = 0; i < numberOfRequests; i++) {
            final UUID targetDossierId = dossierIds.get(i);
            executorService.submit(() -> {
                try {
                    latch.await();
                    RegistryEntryRequestDTO requestDTO = new RegistryEntryRequestDTO(targetDossierId, testDepartment.getId());
                    mockMvc.perform(MockMvcRequestBuilders.post("/api/v1/registry-entries")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(requestDTO))
                                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + registrarToken))
                            .andExpect(status().isCreated());
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }

        latch.countDown();
        Thread.sleep(2000); // give threads time to execute
        executorService.shutdown();

        assertThat(successCount.get()).isEqualTo(numberOfRequests);

        setTenantId(testInstitution.getId());
        List<com.isdox.back.domain.RegistryEntry> entries = registryEntryRepository.findAll();
        assertThat(entries).hasSize(numberOfRequests);

        // Ensure registration numbers are 1, 2, 3, 4, 5 and strictly unique
        List<Long> regNumbers = entries.stream().map(com.isdox.back.domain.RegistryEntry::getRegistrationNumber).sorted().toList();
        for (int i = 0; i < numberOfRequests; i++) {
            assertThat(regNumbers.get(i)).isEqualTo((long) (i + 1));
        }
        clearTenant();
    }
}
