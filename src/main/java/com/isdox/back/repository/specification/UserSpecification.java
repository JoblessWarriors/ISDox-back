package com.isdox.back.repository.specification;

import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.IdentityType;
import com.isdox.back.domain.enums.UserRole;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.jspecify.annotations.NonNull;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class UserSpecification implements Specification<User> {

    private final String firstName;
    private final String lastName;
    private final String email;
    private final Boolean isActive;
    private final Set<UserRole> roles;
    private final IdentityType identityType;
    private final UUID institutionId;
    private final UUID departmentId;

    public UserSpecification(String firstName, String lastName, String email, Boolean isActive, Set<UserRole> roles, IdentityType identityType, UUID institutionId, UUID departmentId) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.isActive = isActive;
        this.roles = roles;
        this.identityType = identityType;
        this.institutionId = institutionId;
        this.departmentId = departmentId;
    }

    @Override
    public Predicate toPredicate(@NonNull Root<User> root, CriteriaQuery<?> query, @NonNull CriteriaBuilder criteriaBuilder) {
        List<Predicate> predicates = new ArrayList<>();

        if (firstName != null && !firstName.isBlank()) {
            predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("firstName")), "%" + firstName.toLowerCase() + "%"));
        }
        if (lastName != null && !lastName.isBlank()) {
            predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("lastName")), "%" + lastName.toLowerCase() + "%"));
        }
        if (email != null && !email.isBlank()) {
            predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), "%" + email.toLowerCase() + "%"));
        }
        if (isActive != null) {
            predicates.add(criteriaBuilder.equal(root.get("isActive"), isActive));
        }
        if (identityType != null) {
            predicates.add(criteriaBuilder.equal(root.get("identityType"), identityType));
        }
        if (institutionId != null) {
            predicates.add(criteriaBuilder.equal(root.get("institutionId"), institutionId));
        }
        if (roles != null && !roles.isEmpty()) {
            predicates.add(root.join("roles").in(roles));
            query.distinct(true);
        }
        if (departmentId != null) {
            predicates.add(criteriaBuilder.equal(root.join("departments").get("id"), departmentId));
            query.distinct(true);
        }

        return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    }
}
