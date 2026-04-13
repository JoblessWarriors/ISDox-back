package com.isdox.back.service;

import com.isdox.back.converter.DossierConverter;
import com.isdox.back.domain.Department;
import com.isdox.back.domain.Document;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.AuditAction;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.dossier.DossierResponseDTO;
import com.isdox.back.dto.dossier.DossierSearchCriteria;
import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.exception.DossierNotFoundException;
import com.isdox.back.exception.UnauthorizedActionException;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.repository.specification.DossierSpecification;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.service.validator.DossierValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;

import com.isdox.back.domain.enums.DocumentRole;
import com.isdox.back.dto.dossier.EmailDispatchRequestDTO;
import com.isdox.back.util.DocumentMetadataExtractor;
import java.time.LocalDate;
import java.util.stream.Collectors;

import static com.isdox.back.converter.DossierConverter.toDossierResponseDTO;
import static org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive;
import static org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization;

@Service
@RequiredArgsConstructor
@Slf4j
public class DossierService {

    private final DossierRepository dossierRepository;
    private final DossierValidator dossierValidator;
    private final StorageService storageService;
    private final AuditLogService auditLogService;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final TransactionTemplate transactionTemplate;
    private final LabelGeneratorService labelGeneratorService;

    @Transactional
    public DossierResponseDTO createDraftDossier() {
        log.info("Creating a new Draft Dossier");

        Dossier newDossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .build();

        Dossier savedDossier = dossierRepository.save(newDossier);
        log.info("Successfully created Draft Dossier with ID: {}", savedDossier.getId());

        return toDossierResponseDTO(savedDossier);
    }

    @Transactional(readOnly = true)
    public Page<DossierResponseDTO> getDossiers(DossierSearchCriteria criteria, Pageable pageable, SecurityUser currentUser) {
        log.info("Fetching dossiers with filters");

        List<UUID> userDepartmentIds = new ArrayList<>();
        if (currentUser.getUser().getRoles().contains(UserRole.SPECIALIST)) {
            User managedUser = userRepository.findById(currentUser.getUser().getId())
                    .orElseThrow(() -> new UnauthorizedActionException("User not found"));
            userDepartmentIds = managedUser.getDepartments().stream()
                    .map(Department::getId)
                    .toList();
        }

        DossierSpecification spec = new DossierSpecification(criteria, currentUser.getUser(), userDepartmentIds);
        Page<Dossier> dossiers = dossierRepository.findAll(spec, pageable);

        return dossiers.map(DossierConverter::toDossierResponseDTO);
    }

    @Transactional
    public DossierResponseDTO updateDossierStatus(UUID id, DossierStatus newStatus, SecurityUser currentUser, String ipAddress) {
        log.info("Updating status for dossier: {} to {}", id, newStatus);

        Dossier dossier;

        if (newStatus == DossierStatus.UNREGISTERED) {
            dossier = dossierValidator.validateAndFetchDraft(id);
            dossierValidator.validateHasDocuments(dossier);
        } else if (newStatus == DossierStatus.IN_WORK) {
            dossier = dossierValidator.fetchDossier(id);
            if (dossier.getStatus() != DossierStatus.REGISTERED) {
                throw new BusinessValidationException("Invalid status transition. Can only transition to IN_WORK from REGISTERED.");
            }
            
            User managedUser = userRepository.findById(currentUser.getUser().getId())
                    .orElseThrow(() -> new UnauthorizedActionException("User not found"));
                    
            if (!managedUser.getRoles().contains(com.isdox.back.domain.enums.UserRole.SPECIALIST)) {
                throw new UnauthorizedActionException("User must have SPECIALIST role to self-assign a dossier.");
            }
            if (dossier.getDepartment() != null && !managedUser.getDepartments().contains(dossier.getDepartment())) {
                throw new UnauthorizedActionException("User must be in the same department as the dossier to self-assign.");
            }
            if (dossier.getAssignedSpecialist() != null && !dossier.getAssignedSpecialist().getId().equals(managedUser.getId())) {
                throw new BusinessValidationException("Dossier is already assigned to another specialist.");
            }
            dossier.setAssignedSpecialist(managedUser);
        } else if (newStatus == DossierStatus.SOLVED) {
            dossier = dossierValidator.fetchDossier(id);
            if (dossier.getStatus() != DossierStatus.IN_WORK) {
                throw new BusinessValidationException("Invalid status transition. Can only transition to SOLVED from IN_WORK.");
            }
            
            if (dossier.getAssignedSpecialist() == null || !dossier.getAssignedSpecialist().getId().equals(currentUser.getUser().getId())) {
                throw new UnauthorizedActionException("Only the assigned specialist can transition the dossier to SOLVED.");
            }
            
            boolean hasResponse = dossier.getDocuments().stream()
                    .anyMatch(doc -> doc.getRole() == DocumentRole.RESPONSE);
            if (!hasResponse) {
                throw new BusinessValidationException("Cannot transition to SOLVED without at least one RESPONSE document attached.");
            }
            
            if (dossier.getRegistryEntry() != null) {
                dossier.getRegistryEntry().setDispatchDate(LocalDate.now());

                dossier.getDocuments().stream()
                        .filter(doc -> doc.getRole() == DocumentRole.REQUEST)
                        .findFirst()
                        .flatMap(DocumentMetadataExtractor::extractSenderName)
                        .ifPresent(sender -> dossier.getRegistryEntry().setRecipient(sender));
            }
        } else {
            throw new BusinessValidationException("Invalid status transition. Can only transition to UNREGISTERED, IN_WORK or SOLVED.");
        }

        dossier.setStatus(newStatus);
        Dossier savedDossier = dossierRepository.save(dossier);

        auditLogService.logAction(
                dossier.getInstitutionId(),
                currentUser.getUser().getId(),
                currentUser.getUsername(),
                AuditAction.UPDATE,
                "Dossier",
                dossier.getId().toString(),
                "Status changed to " + newStatus,
                ipAddress
        );

        log.info("Successfully updated status for dossier: {} to {}", id, newStatus);
        return toDossierResponseDTO(savedDossier);
    }

    public byte[] bulkUpdateDossierStatus(List<UUID> dossierIds, DossierStatus newStatus, SecurityUser currentUser, String ipAddress) {
        log.info("Bulk updating status to {} for {} dossiers", newStatus, dossierIds.size());

        if (newStatus != DossierStatus.ARCHIVED) {
            throw new BusinessValidationException("Bulk status update only supports transitioning to ARCHIVED status.");
        }

        List<Dossier> orderedDossiers = transactionTemplate.execute(status -> {
            if (!currentUser.getUser().getRoles().contains(com.isdox.back.domain.enums.UserRole.ARCHIVIST)) {
                throw new UnauthorizedActionException("Only users with ARCHIVIST role can perform bulk archival.");
            }

            List<Dossier> dossiers = dossierRepository.findAllById(dossierIds);
            if (dossiers.size() != dossierIds.size()) {
                throw new BusinessValidationException("One or more dossiers not found.");
            }

            for (Dossier dossier : dossiers) {
                if (dossier.getStatus() != DossierStatus.SOLVED) {
                    throw new BusinessValidationException("Dossier " + dossier.getId() + " is not in SOLVED status.");
                }

                Document requestDoc = dossier.getDocuments().stream()
                        .filter(doc -> doc.getRole() == DocumentRole.REQUEST)
                        .findFirst()
                        .orElse(null);

                if (requestDoc != null && requestDoc.getType() != null && dossier.getRegistryEntry() != null) {
                    int retentionYears = requestDoc.getType().getRetentionYears() != null ? requestDoc.getType().getRetentionYears() : 5;
                    int regYear = dossier.getRegistryEntry().getRegistrationYear();
                    int retentionDate = regYear + retentionYears;

                    Map<String, String> tags = dossier.getDigitalTags();
                    if (tags == null) {
                        tags = new HashMap<>();
                        dossier.setDigitalTags(tags);
                    }
                    tags.put("Institution Name", dossier.getInstitution() != null ? dossier.getInstitution().getName() : "N/A");
                    tags.put("Department Code", dossier.getDepartment() != null ? dossier.getDepartment().getCode() : "N/A");
                    tags.put("Document Type Name", requestDoc.getType().getName());
                    tags.put("Registration Year", String.valueOf(regYear));
                    tags.put("Retention Date", String.valueOf(retentionDate));
                }

                dossier.setStatus(DossierStatus.ARCHIVED);
                
                auditLogService.logAction(
                        dossier.getInstitutionId(),
                        currentUser.getUser().getId(),
                        currentUser.getUsername(),
                        AuditAction.UPDATE,
                        "Dossier",
                        dossier.getId().toString(),
                        "Status changed to " + newStatus,
                        ipAddress
                );
            }

            dossierRepository.saveAll(dossiers);

            Map<UUID, Dossier> dossierMap = dossiers.stream()
                    .collect(Collectors.toMap(Dossier::getId, d -> d));

            return dossierIds.stream()
                    .map(dossierMap::get)
                    .toList();
        });

        if (orderedDossiers == null) {
            orderedDossiers = Collections.emptyList();
        }

        return labelGeneratorService.generateLabels(orderedDossiers);
    }

    @Transactional
    public void deleteDossier(UUID id) {
        log.info("Deleting dossier: {}", id);

        Dossier dossier = dossierRepository.findById(id)
                .orElseThrow(() -> new DossierNotFoundException("Dossier not found with ID: " + id));

        dossierValidator.validateDossierIsDraft(dossier);

        List<String> storagePaths = dossier.getDocuments().stream()
                .map(Document::getStoragePath)
                .toList();

        dossierRepository.delete(dossier);

        if (isSynchronizationActive()) {
            registerSynchronization(new org.springframework.transaction.support.TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    storagePaths.forEach(storageService::deleteDocumentAsync);
                }
            });
        } else {
            storagePaths.forEach(storageService::deleteDocumentAsync);
        }

        log.info("Successfully deleted dossier: {}", id);
    }

    public void dispatchResponseEmail(UUID dossierId, EmailDispatchRequestDTO dto, SecurityUser currentUser, String ipAddress) {
        log.info("Dispatching response email for dossier: {}", dossierId);

        List<String> docDetails = transactionTemplate.execute(status -> {
            Dossier dossier = dossierRepository.findById(dossierId)
                    .orElseThrow(() -> new DossierNotFoundException("Dossier not found with ID: " + dossierId));

            if (dossier.getStatus() != DossierStatus.SOLVED) {
                throw new BusinessValidationException("Emails can only be dispatched for SOLVED dossiers.");
            }

            if (dossier.getAssignedSpecialist() == null || !dossier.getAssignedSpecialist().getId().equals(currentUser.getUser().getId())) {
                throw new UnauthorizedActionException("Only the assigned specialist can dispatch the response email.");
            }

            Document responseDoc = dossier.getDocuments().stream()
                    .filter(doc -> doc.getRole() == DocumentRole.RESPONSE)
                    .findFirst()
                    .orElseThrow(() -> new BusinessValidationException("No RESPONSE document found in dossier " + dossierId));

            return List.of(
                    responseDoc.getStoragePath(),
                    responseDoc.getOriginalFilename(),
                    dossier.getInstitutionId() != null ? dossier.getInstitutionId().toString() : ""
            );
        });

        if (docDetails == null || docDetails.size() < 3) {
            throw new BusinessValidationException("Failed to retrieve document details for dispatch.");
        }

        String storagePath = docDetails.get(0);
        String originalFilename = docDetails.get(1);
        UUID institutionId = docDetails.get(2).isEmpty() ? null : UUID.fromString(docDetails.get(2));

        emailService.sendDossierResponseEmail(
                dto.recipient(),
                dto.subject(),
                dto.body(),
                () -> storageService.downloadDocumentStream(storagePath),
                originalFilename
        );

        auditLogService.logAction(
                institutionId,
                currentUser.getUser().getId(),
                currentUser.getUsername(),
                AuditAction.UPDATE,
                "Dossier",
                dossierId.toString(),
                "Email dispatched to " + dto.recipient(),
                ipAddress
        );

        log.info("Successfully coordinated email dispatch for dossier: {}", dossierId);
    }
}

