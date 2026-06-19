package com.isdox.back.repository;

import com.isdox.back.domain.DocumentType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DocumentTypeRepository extends JpaRepository<DocumentType, UUID> {
    Optional<DocumentType> findByName(String name);
    Optional<DocumentType> findByNameIgnoreCase(String name);

    @EntityGraph(attributePaths = {"defaultDepartment", "requiredAttachmentTypes"})
    @Query("SELECT dt FROM DocumentType dt")
    List<DocumentType> findAllWithDetails();
}
