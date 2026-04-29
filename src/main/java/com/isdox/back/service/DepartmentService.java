package com.isdox.back.service;

import com.isdox.back.converter.DepartmentConverter;
import com.isdox.back.domain.Department;
import com.isdox.back.domain.enums.AuditAction;
import com.isdox.back.dto.department.DepartmentCreateRequestDTO;
import com.isdox.back.dto.department.DepartmentResponseDTO;
import com.isdox.back.dto.department.DepartmentUpdateRequestDTO;
import com.isdox.back.exception.DepartmentNotFoundException;
import com.isdox.back.repository.DepartmentRepository;
import com.isdox.back.security.SecurityUser;
import com.isdox.back.service.validator.DepartmentValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DepartmentValidator departmentValidator;
    private final AuditLogService auditLogService;

    @Transactional
    public DepartmentResponseDTO createDepartment(DepartmentCreateRequestDTO request, SecurityUser currentUser) {
        log.info("Starting department creation for name: {}", request.name());

        departmentValidator.validateUniqueName(request.name());
        departmentValidator.validateUniqueCode(request.code());

        Department department = Department.builder()
                .name(request.name())
                .code(request.code())
                .description(request.description())
                .institutionId(currentUser.getUser().getInstitutionId())
                .build();

        Department savedDepartment = departmentRepository.save(department);

        log.info("Department {} created successfully by user {}", savedDepartment.getId(), currentUser.getUser().getId());
        auditLogService.logAction(
                currentUser.getUser().getInstitutionId(),
                currentUser.getUser().getId(),
                currentUser.getUsername(),
                AuditAction.CREATE,
                "Department",
                savedDepartment.getId().toString(),
                "Created new department",
                null
        );

        return DepartmentConverter.toDepartmentResponseDTO(savedDepartment);
    }

    @Transactional(readOnly = true)
    public DepartmentResponseDTO getDepartmentById(UUID id) {
        log.info("Fetching department details for ID: {}", id);
        
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with id: " + id));

        return DepartmentConverter.toDepartmentResponseDTO(department);
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponseDTO> getAllDepartments() {
        log.info("Fetching all departments for current institution");
        
        return departmentRepository.findAll().stream()
                .map(DepartmentConverter::toDepartmentResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public DepartmentResponseDTO updateDepartment(UUID id, DepartmentUpdateRequestDTO request, SecurityUser currentUser) {
        log.info("Updating department: {}", id);

        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with id: " + id));

        if (request.name() != null && !request.name().equals(department.getName())) {
            departmentValidator.validateUniqueName(request.name());
            department.setName(request.name());
        }

        if (request.code() != null && !request.code().equals(department.getCode())) {
            departmentValidator.validateUniqueCode(request.code());
            department.setCode(request.code());
        }

        if (request.description() != null) {
            department.setDescription(request.description());
        }

        Department savedDepartment = departmentRepository.save(department);

        log.info("Department {} successfully updated by user {}", id, currentUser.getUser().getId());
        auditLogService.logAction(
                currentUser.getUser().getInstitutionId(),
                currentUser.getUser().getId(),
                currentUser.getUsername(),
                AuditAction.UPDATE,
                "Department",
                savedDepartment.getId().toString(),
                "Updated department details",
                null
        );

        return DepartmentConverter.toDepartmentResponseDTO(savedDepartment);
    }

    @Transactional
    public void deleteDepartment(UUID id, SecurityUser currentUser) {
        log.info("Deleting department: {}", id);

        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with id: " + id));

        departmentValidator.validateNoLinkedEntities(id);

        departmentRepository.delete(department);

        log.info("Department {} successfully deleted by user {}", id, currentUser.getUser().getId());
        auditLogService.logAction(
                currentUser.getUser().getInstitutionId(),
                currentUser.getUser().getId(),
                currentUser.getUsername(),
                AuditAction.DELETE,
                "Department",
                id.toString(),
                "Deleted department",
                null
        );
    }
}
