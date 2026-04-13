package com.isdox.back.dto.dossier;

import com.isdox.back.domain.enums.DossierStatus;

import java.time.Instant;
import java.util.UUID;

public record DossierSearchCriteria(
        UUID id,
        DossierStatus status,
        UUID departmentId,
        UUID assignedSpecialistId,
        UUID createdBy,
        Instant createdAfter,
        Instant createdBefore,
        Long registrationNumber,
        String cnp,
        String name
) {
}
