package com.isdox.back.repository;

import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.enums.DossierStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DossierRepository extends JpaRepository<Dossier, UUID> {
    List<Dossier> findByStatus(DossierStatus status);
    List<Dossier> findByDepartmentIdAndStatus(UUID departmentId, DossierStatus status);
    List<Dossier> findByAssignedSpecialistId(UUID specialistId);
}
