package com.isdox.back.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.isdox.back.BaseIntegrationTest;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.Institution;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.TokenRequest;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.repository.InstitutionRepository;
import com.isdox.back.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MultitenancyIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DossierRepository dossierRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private Institution institutionA;
    private Institution institutionB;

    @BeforeEach
    void setUp() {
        dossierRepository.deleteAll();
        userRepository.deleteAll();
        // Delete all institutions EXCEPT the system one to avoid breaking other tests
        institutionRepository.findAll().stream()
                .filter(inst -> !inst.getId().equals(TenantContext.SYSTEM_TENANT_ID))
                .forEach(inst -> institutionRepository.delete(inst));

        institutionA = institutionRepository.save(Institution.builder()
                .name("Institution A")
                .cif("CIF-A")
                .isActive(true)
                .build());

        institutionB = institutionRepository.save(Institution.builder()
                .name("Institution B")
                .cif("CIF-B")
                .isActive(true)
                .build());

        TenantContext.setTenantId(institutionA.getId());
        userRepository.save(User.builder()
                .email("userA@test.com")
                .passwordHash(passwordEncoder.encode("password"))
                .firstName("User")
                .lastName("A")
                .identityType(IdentityType.CI)
                .identityNumber("ID-A")
                .roles(Set.of(UserRole.OPERATOR))
                .institutionId(institutionA.getId())
                .isActive(true)
                .build());
        TenantContext.clearTenant();

        TenantContext.setTenantId(institutionB.getId());
        userRepository.save(User.builder()
                .email("userB@test.com")
                .passwordHash(passwordEncoder.encode("password"))
                .firstName("User")
                .lastName("B")
                .identityType(IdentityType.CI)
                .identityNumber("ID-B")
                .roles(Set.of(UserRole.OPERATOR))
                .institutionId(institutionB.getId())
                .isActive(true)
                .build());
        TenantContext.clearTenant();
    }

    @Test
    void shouldStrictlyIsolateDataBetweenTenants() throws Exception {
        authenticate("userA@test.com", "password");

        TenantContext.setTenantId(institutionA.getId());
        Dossier dossierA = dossierRepository.save(Dossier.builder()
                .status(DossierStatus.DRAFT)
                .build());
        TenantContext.clearTenant();

        authenticate("userB@test.com", "password");

        TenantContext.setTenantId(institutionB.getId());
        Dossier dossierB = dossierRepository.save(Dossier.builder()
                .status(DossierStatus.DRAFT)
                .build());
        TenantContext.clearTenant();

        TenantContext.setTenantId(institutionA.getId());
        assertThat(dossierRepository.findAll()).hasSize(1);
        assertThat(dossierRepository.findAll().getFirst().getId()).isEqualTo(dossierA.getId());
        TenantContext.clearTenant();

        TenantContext.setTenantId(institutionB.getId());
        assertThat(dossierRepository.findAll()).hasSize(1);
        assertThat(dossierRepository.findAll().getFirst().getId()).isEqualTo(dossierB.getId());
        TenantContext.clearTenant();
    }

    private void authenticate(String email, String password) throws Exception {
        TokenRequest request = new TokenRequest(email, password);
        mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}
