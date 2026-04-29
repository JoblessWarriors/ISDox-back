package com.isdox.back.repository;

import com.isdox.back.domain.RegistryEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface RegistryEntryRepository extends JpaRepository<RegistryEntry, UUID> {
    @Query("SELECT MAX(r.registrationNumber) FROM RegistryEntry r WHERE r.institutionId = :institutionId AND r.registrationYear = :year")
    Optional<Long> findMaxRegistrationNumberForYear(@Param("institutionId") UUID institutionId, @Param("year") Integer year);

    @Query(value = "SELECT pg_advisory_xact_lock(hashtext(CAST(:institutionId AS text)), :year)", nativeQuery = true)
    void acquireRegistrationLock(@Param("institutionId") UUID institutionId, @Param("year") Integer year);
}
