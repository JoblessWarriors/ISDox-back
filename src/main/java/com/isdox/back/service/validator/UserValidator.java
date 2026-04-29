package com.isdox.back.service.validator;

import com.isdox.back.domain.Department;
import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.repository.DepartmentRepository;
import com.isdox.back.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UserValidator {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    public void validateEmailUniqueness(String email) {
        if (userRepository.findByEmailGlobal(email).isPresent()) {
            throw new BusinessValidationException("Email already in use");
        }
    }

    public void validateIdentityNumberUniqueness(String identityNumber) {
        if (userRepository.findByIdentityNumberGlobal(identityNumber).isPresent()) {
            throw new BusinessValidationException("Identity number already in use");
        }
    }

    public Set<Department> validateAndFetchDepartments(Set<UUID> departmentIds, UUID targetInstitutionId, boolean isSuperAdmin) {
        if (departmentIds == null || departmentIds.isEmpty()) {
            return new HashSet<>();
        }

        Collection<Department> fetchedDepartments = isSuperAdmin ?
                departmentRepository.findAllByIdGlobal(departmentIds) :
                departmentRepository.findAllById(departmentIds);

        Set<Department> departments = new HashSet<>(fetchedDepartments);
        
        if (departments.size() != departmentIds.size()) {
            throw new BusinessValidationException("One or more departments not found");
        }

        boolean allMatch = departments.stream().allMatch(d -> d.getInstitutionId().equals(targetInstitutionId));
        if (!allMatch) {
            throw new BusinessValidationException("Cannot assign departments from a different institution");
        }

        return departments;
    }

    public void validatePasswordChange(String oldPassword, String newPassword, String confirmedPassword, String currentHash) {
        if (!passwordEncoder.matches(oldPassword, currentHash)) {
            throw new BusinessValidationException("Incorrect old password.");
        }

        if (!newPassword.equals(confirmedPassword)) {
            throw new BusinessValidationException("New password and confirmed password do not match.");
        }
    }
}
