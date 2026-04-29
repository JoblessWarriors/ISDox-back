package com.isdox.back.event;

import com.isdox.back.clients.llm.LlmServiceClient;
import com.isdox.back.clients.llm.dto.RagIngestRequestDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class RagIngestionEventListener {

    private final LlmServiceClient llmServiceClient;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleDocumentProcessedEvent(DocumentProcessedEvent event) {
        var document = event.getDocument();
        var aiResult = event.getAiResult();

        log.info("Asynchronously indexing document {} to RAG", document.getId());

        try {
            var extractedFields = new HashMap<String, String>();
            if (aiResult.extractionResponse() != null && aiResult.extractionResponse().standardFields() != null) {
                var sf = aiResult.extractionResponse().standardFields();
                putIfPresent(extractedFields, "cnp", sf.cnp());
                putIfPresent(extractedFields, "nume_prenume", sf.numePrenume());
                putIfPresent(extractedFields, "serie_buletin", sf.serieBuletin());
                putIfPresent(extractedFields, "nr_buletin", sf.nrBuletin());
                putIfPresent(extractedFields, "nr_document", sf.nrDocument());
                putIfPresent(extractedFields, "data_document", sf.dataDocument());
                putIfPresent(extractedFields, "judet", sf.judet());
                putIfPresent(extractedFields, "localitate", sf.localitate());
                putIfPresent(extractedFields, "strada", sf.strada());
                putIfPresent(extractedFields, "cui", sf.cui());
                putIfPresent(extractedFields, "telefon", sf.telefon());
                putIfPresent(extractedFields, "email", sf.email());
            }

            var requestDTO = RagIngestRequestDTO.builder()
                    .instituteId(document.getDossier().getInstitutionId())
                    .documentId(document.getId().toString())
                    .text(aiResult.fullText())
                    .lang("ro")
                    .extractedFields(extractedFields)
                    .docType(aiResult.documentType())
                    .docRole(aiResult.documentRole())
                    .department(aiResult.department())
                    .retention(null)
                    .nomenclatorId(null)
                    .dossierId(document.getDossier().getId().toString())
                    .fraudRiskLevel(aiResult.fraudRiskLevel())
                    .fraudRiskScore(aiResult.fraudRiskScore())
                    .fraudTotalFindings(aiResult.fraudTotalFindings())
                    .build();

            llmServiceClient.ingestDocument(requestDTO);
        } catch (Exception e) {
            log.error("Failed to ingest document {} into RAG", document.getId(), e);
        }
    }

    private void putIfPresent(Map<String, String> map, String key, com.isdox.back.clients.extraction.dto.ExtractedFieldDTO field) {
        if (field != null && field.value() != null) {
            map.put(key, field.value());
        }
    }
}
