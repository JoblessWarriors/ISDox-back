package com.isdox.back.repository;

import com.isdox.back.domain.RegistryEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RegistryEntryRepository extends JpaRepository<RegistryEntry, UUID> {
    Optional<RegistryEntry> findByRegistrationNumberAndRegistrationYear(Long registrationNumber, Integer registrationYear);
}
