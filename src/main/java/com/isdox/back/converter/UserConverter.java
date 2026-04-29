package com.isdox.back.converter;

import com.isdox.back.domain.User;
import com.isdox.back.domain.enums.UserRole;
import com.isdox.back.dto.department.DepartmentResponseDTO;
import com.isdox.back.dto.user.UserResponseDTO;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.HashSet;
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
                        .map(DepartmentConverter::toDepartmentResponseDTO)
                        .collect(Collectors.toSet()) :
                Collections.emptySet();

        Set<UserRole> roles = user.getRoles() != null ? new HashSet<>(user.getRoles()) : Collections.emptySet();

        return new UserResponseDTO(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getProfileImageUrl(),
                user.getIdentityType(),
                user.getIdentityNumber(),
                roles,
                departments,
                user.isActive(),
                user.getInstitutionId(),
                user.getCreatedBy(),
                user.getCreatedAt()
        );
    }
}
