package com.isdox.back.service.validator;

import com.isdox.back.domain.Department;
import com.isdox.back.domain.Document;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.DocumentRole;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.exception.DepartmentNotFoundException;
import com.isdox.back.exception.DossierNotFoundException;
import com.isdox.back.exception.UserNotFoundException;
import com.isdox.back.repository.DepartmentRepository;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RegistryEntryValidator {

    private final UserRepository userRepository;
    private final DossierRepository dossierRepository;
    private final DepartmentRepository departmentRepository;

    public User validateAndFetchRegistrar(UUID registrarId) {
        return userRepository.findById(registrarId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + registrarId));
    }

    public Dossier validateAndFetchUnregisteredDossier(UUID dossierId, UUID registrarInstitutionId) {
        Dossier dossier = dossierRepository.findById(dossierId)
                .orElseThrow(() -> new DossierNotFoundException("Dossier not found with ID: " + dossierId));

        if (!dossier.getInstitutionId().equals(registrarInstitutionId)) {
            throw new BusinessValidationException("Action not allowed. Cross-tenant access denied.");
        }

        if (dossier.getStatus() != DossierStatus.UNREGISTERED) {
            throw new BusinessValidationException("Dossier must be in UNREGISTERED status to be registered. Current status: " + dossier.getStatus());
        }

        return dossier;
    }

    public Department validateAndFetchDepartment(UUID departmentId) {
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with ID: " + departmentId));
    }

    public Document validateAndGetRequestDocument(Dossier dossier) {
        List<Document> requestDocuments = dossier.getDocuments().stream()
                .filter(doc -> doc.getRole() == DocumentRole.REQUEST)
                .toList();

        if (requestDocuments.size() != 1) {
            throw new BusinessValidationException("Dossier must have exactly one document with role REQUEST to be registered.");
        }

        return requestDocuments.getFirst();
    }
}
