package com.isdox.back.service;

import com.isdox.back.domain.Department;
import com.isdox.back.domain.Document;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.RegistryEntry;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.AuditAction;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.dto.registry.RegistryEntryRequestDTO;
import com.isdox.back.dto.registry.RegistryEntryResponseDTO;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.repository.RegistryEntryRepository;
import com.isdox.back.service.validator.RegistryEntryValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static com.isdox.back.converter.RegistryEntryConverter.toRegistryEntryResponseDTO;
import static com.isdox.back.util.DocumentMetadataExtractor.extractSender;
import static com.isdox.back.util.DocumentMetadataExtractor.extractSummary;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegistryEntryService {

    private final RegistryEntryRepository registryEntryRepository;
    private final DossierRepository dossierRepository;
    private final RegistryEntryValidator registryEntryValidator;
    private final AuditLogService auditLogService;

    @Transactional
    public RegistryEntryResponseDTO createRegistryEntry(RegistryEntryRequestDTO requestDTO, UUID registrarId) {
        log.info("Starting registry entry creation for dossier: {} by registrar: {}", requestDTO.dossierId(), registrarId);

        User registrar = registryEntryValidator.validateAndFetchRegistrar(registrarId);
        Dossier dossier = registryEntryValidator.validateAndFetchUnregisteredDossier(requestDTO.dossierId(), registrar.getInstitutionId());
        Department department = registryEntryValidator.validateAndFetchDepartment(requestDTO.departmentId());
        Document requestDocument = registryEntryValidator.validateAndGetRequestDocument(dossier);

        String sender = extractSender(requestDocument);
        String summary = extractSummary(requestDocument);

        int currentYear = LocalDate.now().getYear();
        Long nextRegistrationNumber = generateRegistrationNumber(dossier.getInstitutionId(), currentYear);

        RegistryEntry registryEntry = buildRegistryEntry(dossier, nextRegistrationNumber, currentYear, sender, summary, registrar);
        RegistryEntry savedRegistryEntry = registryEntryRepository.save(registryEntry);

        updateDossierAfterRegistration(dossier, department, savedRegistryEntry);
        logRegistrationAction(registrar, dossier, department, nextRegistrationNumber, currentYear);

        log.info("Successfully created registry entry with number: {}/{} for dossier: {}", nextRegistrationNumber, currentYear, dossier.getId());

        return toRegistryEntryResponseDTO(savedRegistryEntry);
    }

    private Long generateRegistrationNumber(UUID institutionId, int currentYear) {
        registryEntryRepository.acquireRegistrationLock(institutionId, currentYear);
        return registryEntryRepository.findMaxRegistrationNumberForYear(institutionId, currentYear)
                .map(maxNum -> maxNum + 1)
                .orElse(1L);
    }

    private RegistryEntry buildRegistryEntry(Dossier dossier, Long registrationNumber, int registrationYear, String sender, String summary, User registrar) {
        return RegistryEntry.builder()
                .dossier(dossier)
                .registrationNumber(registrationNumber)
                .registrationYear(registrationYear)
                .registrationDate(LocalDate.now())
                .externalDocNumber(registrationNumber + "/" + registrationYear)
                .sender(sender)
                .summary(summary)
                .registeredBy(registrar)
                .build();
    }

    private void updateDossierAfterRegistration(Dossier dossier, Department department, RegistryEntry savedRegistryEntry) {
        dossier.setStatus(DossierStatus.REGISTERED);
        dossier.setDepartment(department);
        dossier.setRegistryEntry(savedRegistryEntry);
        dossierRepository.save(dossier);
    }

    private void logRegistrationAction(User registrar, Dossier dossier, Department department, Long registrationNumber, int registrationYear) {
        String changes = String.format("{\"registrationNumber\": %d, \"registrationYear\": %d, \"departmentId\": \"%s\"}", 
                registrationNumber, registrationYear, department.getId());

        auditLogService.logAction(
                dossier.getInstitutionId(),
                registrar.getId(),
                registrar.getFirstName() + " " + registrar.getLastName(),
                AuditAction.REGISTER,
                "Dossier",
                dossier.getId().toString(),
                changes,
                null
        );
    }
}

