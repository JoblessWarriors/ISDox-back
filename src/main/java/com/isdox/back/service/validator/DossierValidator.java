package com.isdox.back.service.validator;

import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.exception.DossierNotFoundException;
import com.isdox.back.repository.DossierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DossierValidator {

    private final DossierRepository dossierRepository;

    public void validateUploadAllowed(Dossier dossier, User uploader) {
        if (dossier.getStatus() == DossierStatus.DRAFT) {
            return;
        }
        if (dossier.getStatus() == DossierStatus.IN_WORK && uploader.getRoles() != null && uploader.getRoles().contains(UserRole.SPECIALIST)) {
            return;
        }
        throw new BusinessValidationException("Action not allowed. You cannot upload documents to a dossier in this state.");
    }

    public Dossier validateAndFetchDraft(UUID dossierId) {
        Dossier dossier = dossierRepository.findById(dossierId)
                .orElseThrow(() -> new DossierNotFoundException("Dossier not found with ID: " + dossierId));

        validateDossierIsDraft(dossier);
        return dossier;
    }

    public Dossier fetchDossier(UUID dossierId) {
        return dossierRepository.findById(dossierId)
                .orElseThrow(() -> new DossierNotFoundException("Dossier not found with ID: " + dossierId));
    }

    public void validateExists(UUID dossierId) {
        if (!dossierRepository.existsById(dossierId)) {
            throw new DossierNotFoundException("Dossier not found with ID: " + dossierId);
        }
    }

    public void validateDossierIsDraft(Dossier dossier) {
        if (dossier.getStatus() != DossierStatus.DRAFT) {
            throw new BusinessValidationException("Action not allowed. Dossier is not in DRAFT status.");
        }
    }

    public void validateHasDocuments(Dossier dossier) {
        if (dossier.getDocuments() == null || dossier.getDocuments().isEmpty()) {
            throw new BusinessValidationException("Action not allowed. Dossier must have at least one document attached.");
        }
    }
}
