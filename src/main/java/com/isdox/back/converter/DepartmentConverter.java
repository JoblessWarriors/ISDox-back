package com.isdox.back.converter;

import com.isdox.back.domain.Department;
import com.isdox.back.dto.department.DepartmentResponseDTO;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DepartmentConverter {

    public static DepartmentResponseDTO toDepartmentResponseDTO(Department department) {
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
