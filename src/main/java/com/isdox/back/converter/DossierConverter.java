package com.isdox.back.converter;

import com.isdox.back.domain.Dossier;
import com.isdox.back.dto.dossier.DossierResponseDTO;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Collections;

import static com.isdox.back.converter.DepartmentConverter.toDepartmentResponseDTO;
import static com.isdox.back.converter.RegistryEntryConverter.toRegistryEntryResponseDTO;
import static com.isdox.back.converter.UserConverter.toUserResponseDTO;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DossierConverter {

    public static DossierResponseDTO toDossierResponseDTO(Dossier dossier) {
        if (dossier == null) {
            return null;
        }

        return new DossierResponseDTO(
                dossier.getId(),
                dossier.getStatus(),
                toDepartmentResponseDTO(dossier.getDepartment()),
                toUserResponseDTO(dossier.getAssignedSpecialist()),
                toRegistryEntryResponseDTO(dossier.getRegistryEntry()),
                dossier.getDocuments() != null ? dossier.getDocuments().stream().map(DocumentConverter::toDocumentResponseDTO).toList() : Collections.emptyList(),
                dossier.getCreatedBy(),
                dossier.getCreatedAt()
        );
    }
}
