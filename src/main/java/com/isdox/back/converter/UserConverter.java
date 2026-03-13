package com.isdox.back.converter;

import com.isdox.back.domain.Department;
import com.isdox.back.domain.User;
import com.isdox.back.dto.DepartmentResponseDTO;
import com.isdox.back.dto.UserResponseDTO;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class UserConverter {

    public static UserResponseDTO toUserResponseDTO(User user) {
        if (user == null) {
            return null;
        }

        Set<DepartmentResponseDTO> departments = user.getDepartments() != null ?
                user.getDepartments().stream()
                        .map(UserConverter::toDepartmentResponseDTO)
                        .collect(Collectors.toSet()) :
                Collections.emptySet();

        return new UserResponseDTO(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getProfileImageUrl(),
                user.getIdentityType(),
                user.getIdentityNumber(),
                user.getRoles(),
                departments,
                user.isActive(),
                user.getInstitutionId(),
                user.getCreatedBy(),
                user.getCreatedAt()
        );
    }
    
    private static DepartmentResponseDTO toDepartmentResponseDTO(Department department) {
        if (department == null) {
            return null;
        }
        return new DepartmentResponseDTO(
                department.getId(),
                department.getName(),
                department.getCode(),
                department.getDescription()
        );
    }
}
