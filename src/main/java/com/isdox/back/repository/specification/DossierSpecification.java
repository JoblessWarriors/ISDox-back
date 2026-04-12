package com.isdox.back.repository.specification;

import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.enums.DossierStatus;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.jspecify.annotations.NonNull;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class DossierSpecification implements Specification<Dossier> {
    private final UUID id;
    private final DossierStatus status;
    private final UUID departmentId;
    private final UUID assignedSpecialistId;
    private final UUID createdBy;
    private final Instant createdAfter;
    private final Instant createdBefore;
    private final Integer registrationYear;

    public DossierSpecification(UUID id, DossierStatus status, UUID departmentId, UUID assignedSpecialistId, UUID createdBy, Instant createdAfter, Instant createdBefore, Integer registrationYear) {
        this.id = id;
        this.status = status;
        this.departmentId = departmentId;
        this.assignedSpecialistId = assignedSpecialistId;
        this.createdBy = createdBy;
        this.createdAfter = createdAfter;
        this.createdBefore = createdBefore;
        this.registrationYear = registrationYear;
    }

    @Override
    public Predicate toPredicate(@NonNull Root<Dossier> root, CriteriaQuery<?> query, @NonNull CriteriaBuilder criteriaBuilder) {
        List<Predicate> predicates = new ArrayList<>();

        if (id != null) {
            predicates.add(criteriaBuilder.equal(root.get("id"), id));
        }
        if (status != null) {
            predicates.add(criteriaBuilder.equal(root.get("status"), status));
        }
        if (departmentId != null) {
            predicates.add(criteriaBuilder.equal(root.join("department").get("id"), departmentId));
        }
        if (assignedSpecialistId != null) {
            predicates.add(criteriaBuilder.equal(root.join("assignedSpecialist").get("id"), assignedSpecialistId));
        }
        if (createdBy != null) {
            predicates.add(criteriaBuilder.equal(root.get("createdBy"), createdBy));
        }
        if (createdAfter != null) {
            predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("createdAt"), createdAfter));
        }
        if (createdBefore != null) {
            predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("createdAt"), createdBefore));
        }
        if (registrationYear != null) {
            predicates.add(criteriaBuilder.equal(root.join("registryEntry").get("registrationYear"), registrationYear));
        }

        return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    }
}