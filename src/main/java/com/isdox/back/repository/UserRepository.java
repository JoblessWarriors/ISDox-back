package com.isdox.back.repository;

import com.isdox.back.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {
    @Query(value = "SELECT * FROM app_users WHERE email = :email", nativeQuery = true)
    Optional<User> findByEmailGlobal(@Param("email") String email);

    @Query(value = "SELECT * FROM app_users WHERE identity_number = :identityNumber", nativeQuery = true)
    Optional<User> findByIdentityNumberGlobal(@Param("identityNumber") String identityNumber);

    @Query(value = "SELECT * FROM app_users WHERE id = :id", nativeQuery = true)
    Optional<User> findByIdGlobal(@Param("id") UUID id);

    @Query(value = "SELECT department_id FROM user_departments WHERE user_id = :userId", nativeQuery = true)
    List<UUID> findDepartmentIdsByUserId(@Param("userId") UUID userId);

    boolean existsByDepartmentsId(UUID departmentId);
}