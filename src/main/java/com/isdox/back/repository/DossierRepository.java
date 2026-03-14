package com.isdox.back.repository;

import com.isdox.back.domain.Dossier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DossierRepository extends JpaRepository<Dossier, UUID> {
    boolean existsByDepartmentId(UUID departmentId);
}
