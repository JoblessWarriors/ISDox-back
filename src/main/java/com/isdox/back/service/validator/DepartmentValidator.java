package com.isdox.back.service.validator;

import com.isdox.back.exception.BusinessValidationException;
import com.isdox.back.repository.DepartmentRepository;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DepartmentValidator {

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final DossierRepository dossierRepository;

    public void validateUniqueName(String name) {
        if (departmentRepository.existsByName(name)) {
            throw new BusinessValidationException("A department with this name already exists in the institution.");
        }
    }

    public void validateUniqueCode(String code) {
        if (departmentRepository.existsByCode(code)) {
            throw new BusinessValidationException("A department with this code already exists in the institution.");
        }
    }

    public void validateNoLinkedEntities(UUID departmentId) {
        if (userRepository.existsByDepartmentsId(departmentId)) {
            throw new BusinessValidationException("Cannot delete department because it is assigned to one or more users.");
        }

        if (dossierRepository.existsByDepartmentId(departmentId)) {
            throw new BusinessValidationException("Cannot delete department because there are dossiers linked to it.");
        }
    }
}
