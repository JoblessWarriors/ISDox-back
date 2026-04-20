package com.isdox.back.repository;

import com.isdox.back.domain.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, UUID> {
    @Query(value = "SELECT * FROM departments WHERE id IN (:ids)", nativeQuery = true)
    List<Department> findAllByIdGlobal(@Param("ids") Iterable<UUID> ids);

    boolean existsByName(String name);
    boolean existsByCode(String code);
    
    Optional<Department> findByNameIgnoreCase(String name);
}
