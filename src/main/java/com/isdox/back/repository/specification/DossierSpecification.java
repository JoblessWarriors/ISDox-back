package com.isdox.back.repository.specification;

import com.isdox.back.domain.Document;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.dossier.DossierSearchCriteria;
import jakarta.persistence.criteria.*;
import org.jspecify.annotations.NonNull;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class DossierSpecification implements Specification<Dossier> {
    private final DossierSearchCriteria criteria;
    private final User currentUser;
    private final List<UUID> userDepartmentIds;

    public DossierSpecification(DossierSearchCriteria criteria, User currentUser, List<UUID> userDepartmentIds) {
        this.criteria = criteria;
        this.currentUser = currentUser;
        this.userDepartmentIds = userDepartmentIds != null ? userDepartmentIds : new ArrayList<>();
    }

    @Override
    public Predicate toPredicate(@NonNull Root<Dossier> root, CriteriaQuery<?> query, @NonNull CriteriaBuilder criteriaBuilder) {
        List<Predicate> predicates = new ArrayList<>();

        if (criteria.id() != null) {
            predicates.add(criteriaBuilder.equal(root.get("id"), criteria.id()));
        }
        if (criteria.status() != null) {
            predicates.add(criteriaBuilder.equal(root.get("status"), criteria.status()));
        }
        if (criteria.departmentId() != null) {
            predicates.add(criteriaBuilder.equal(root.join("department").get("id"), criteria.departmentId()));
        }
        if (criteria.assignedSpecialistId() != null) {
            predicates.add(criteriaBuilder.equal(root.join("assignedSpecialist").get("id"), criteria.assignedSpecialistId()));
        }
        if (criteria.createdBy() != null) {
            predicates.add(criteriaBuilder.equal(root.get("createdBy"), criteria.createdBy()));
        }
        if (criteria.createdAfter() != null) {
            predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("createdAt"), criteria.createdAfter()));
        }
        if (criteria.createdBefore() != null) {
            predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("createdAt"), criteria.createdBefore()));
        }
        if (criteria.registrationNumber() != null) {
            predicates.add(criteriaBuilder.equal(root.join("registryEntry").get("registrationNumber"), criteria.registrationNumber()));
        }

        if (StringUtils.hasText(criteria.cnp()) || StringUtils.hasText(criteria.name())) {
            Join<Dossier, Document> documentJoin = root.join("documents", JoinType.INNER);
            
            if (StringUtils.hasText(criteria.cnp())) {
                String cnp = escapeJsonString(criteria.cnp());
                String jsonPath = String.format("$[*] ? (@.key like_regex \"^(cnp|cod numeric personal)$\" flag \"i\" && @.value == \"%s\")", cnp);
                predicates.add(criteriaBuilder.isTrue(
                        criteriaBuilder.function("jsonb_path_exists", Boolean.class, 
                                documentJoin.get("metadata"), 
                                criteriaBuilder.literal(jsonPath))
                ));
            }
            if (StringUtils.hasText(criteria.name())) {
                String regexEscapedName = escapePosixRegex(criteria.name());
                String name = escapeJsonString(regexEscapedName);
                String jsonPath = String.format("$[*] ? (@.key like_regex \"^(name|nume|numele|nume/prenume)$\" flag \"i\" && @.value like_regex \"%s\" flag \"i\")", name);
                predicates.add(criteriaBuilder.isTrue(
                        criteriaBuilder.function("jsonb_path_exists", Boolean.class, 
                                documentJoin.get("metadata"), 
                                criteriaBuilder.literal(jsonPath))
                ));
            }
        }

        buildRbacPredicate(root, criteriaBuilder).ifPresent(predicates::add);


        if (StringUtils.hasText(criteria.cnp()) || StringUtils.hasText(criteria.name())) {
            query.distinct(true);
        }

        return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    }

    private String escapeJsonString(String input) {
        if (input == null) return null;
        return input.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String escapePosixRegex(String input) {
        if (input == null) return null;
        return input.replaceAll("([\\\\.\\[\\]^$*+?{}()|])", "\\\\$1");
    }

    private Optional<Predicate> buildRbacPredicate(Root<Dossier> root, CriteriaBuilder cb) {
        List<Predicate> rolePredicates = new ArrayList<>();

        if (currentUser.getRoles().contains(UserRole.SUPER_ADMIN) || currentUser.getRoles().contains(UserRole.INSTITUTION_ADMIN)) {

            if (currentUser.getRoles().contains(UserRole.INSTITUTION_ADMIN)) {
                return Optional.of(cb.equal(root.get("institutionId"), currentUser.getInstitutionId()));
            }
            return Optional.empty();
        }

        if (currentUser.getRoles().contains(UserRole.ARCHIVIST)) {
            rolePredicates.add(cb.or(
                    cb.equal(root.get("status"), DossierStatus.ARCHIVED),
                    cb.equal(root.get("status"), DossierStatus.SOLVED)
            ));
        }
        if (currentUser.getRoles().contains(UserRole.SPECIALIST)) {
            if (!userDepartmentIds.isEmpty()) {
                Predicate deptIn = root.join("department", JoinType.LEFT).get("id").in(userDepartmentIds);
                rolePredicates.add(cb.or(
                        deptIn,
                        cb.equal(root.get("status"), DossierStatus.ARCHIVED)
                ));
            } else {
                rolePredicates.add(cb.equal(root.get("status"), DossierStatus.ARCHIVED));
            }
        }
        if (currentUser.getRoles().contains(UserRole.REGISTRAR)) {
            rolePredicates.add(cb.equal(root.get("institutionId"), currentUser.getInstitutionId()));
        }

        if (rolePredicates.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(cb.or(rolePredicates.toArray(new Predicate[0])));
    }
}
