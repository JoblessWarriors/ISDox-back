package com.isdox.back.service;

import com.isdox.back.converter.DossierConverter;
import com.isdox.back.domain.Dossier;
import com.isdox.back.domain.enums.DossierStatus;
import com.isdox.back.dto.dossier.DossierResponseDTO;
import com.isdox.back.repository.DossierRepository;
import com.isdox.back.repository.specification.DossierSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DossierService {

    private final DossierRepository dossierRepository;

    @Transactional
    public DossierResponseDTO createDraftDossier() {
        log.info("Creating a new Draft Dossier");
        
        Dossier newDossier = Dossier.builder()
                .status(DossierStatus.DRAFT)
                .build();
                
        Dossier savedDossier = dossierRepository.save(newDossier);
        log.info("Successfully created Draft Dossier with ID: {}", savedDossier.getId());
        
        return DossierConverter.toDossierResponseDTO(savedDossier);
    }

    @Transactional(readOnly = true)
    public Page<DossierResponseDTO> getDossiers(DossierSpecification spec, Pageable pageable) {
        log.info("Fetching dossiers with filters");
        
        Page<Dossier> dossiers = dossierRepository.findAll(spec, pageable);
        
        return dossiers.map(DossierConverter::toDossierResponseDTO);
    }
}
