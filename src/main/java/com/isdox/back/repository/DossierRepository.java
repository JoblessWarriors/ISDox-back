package com.isdox.back.repository;

import com.isdox.back.domain.Dossier;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.lang.NonNullApi;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DossierRepository extends JpaRepository<Dossier, UUID>, JpaSpecificationExecutor<Dossier> {

    @SuppressWarnings("NullableProblems")
    @Override
    @EntityGraph(attributePaths = {"department", "assignedSpecialist", "registryEntry"})
    Page<Dossier> findAll(@Nullable Specification<Dossier> spec, @NonNull Pageable pageable);

    boolean existsByDepartmentId(UUID departmentId);
}
