package com.isdox.back.repository;

import com.isdox.back.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);
    
    @Query(value = "SELECT * FROM app_users WHERE email = :email", nativeQuery = true)
    Optional<User> findByEmailGlobal(String email);
    
    Optional<User> findByIdentityNumber(String identityNumber);
}
