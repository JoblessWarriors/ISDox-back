package com.isdox.back.repository;

import com.isdox.back.domain.Document;
import com.isdox.back.domain.enums.DocumentRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {
    List<Document> findByDossierId(UUID dossierId);
    List<Document> findByDossierIdAndRole(UUID dossierId, DocumentRole role);
}
