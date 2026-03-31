package com.isdox.back.service.validator;

import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.enums.DossierStatus;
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

    public Dossier validateAndFetchDraft(UUID dossierId) {
        Dossier dossier = dossierRepository.findById(dossierId)
                .orElseThrow(() -> new DossierNotFoundException("Dossier not found with ID: " + dossierId));

        if (dossier.getStatus() != DossierStatus.DRAFT) {
            throw new BusinessValidationException("Documents can only be uploaded to DRAFT dossiers");
        }
        return dossier;
    }
}
