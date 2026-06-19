# AI Services Integration State

**Last Updated:** Thursday, 16 April 2026

## Completed Integrations

### OCR Service (Module 1)
- **Status:** **COMPLETED**
- **Changes made:**
  - Unified OCR DTOs (`OcrResponseDTO`, `OcrMetadataDTO`, `OcrPageEnrichmentDTO`). Removed legacy image and document response DTOs.
  - Updated `OcrServiceClient` to use a single `performOcr` method that routes all files to the `/ocr/process` endpoint.
  - Formally typed the downstream JSON payloads by implementing `SensitiveElementsDTO`, `DetectionItemDTO`, and `CiClassificationDTO` instead of relying on `Map<String, Object>`.
  - Refined `DocumentAnalyzerService` to robustly aggregate OCR page enrichments (`hasStamp`, `hasSignature`, `stampCount`, `signatureCount`, `isCi`, `ciType`, `ciConfidence`).
  - Added logic in `DocumentService` to map these OCR elements into the Document's JSONB metadata column and automatically assess a `FraudRiskLevel.MEDIUM` if required documents ("Contract" or "Official Request") are missing a signature.
  - CI Classifier automatically overrides the document type if it confidently detects an identity document.

### Segmentation Service (Module 2) - replacing Classification
- **Status:** **COMPLETED**
- **Changes made:**
  - Replaced the legacy `Classification Service` with the new `Segmentation Service` based on the AI documentation.
  - Added new `SegmentationServiceClient`, `SegmentationServiceConfig`, and related DTOs (`SegmentationResponseDTO`, `ClassifiedPageDTO`, `DossierDTO`).
  - Updated `DocumentAnalyzerService` to post the `OcrResponseDTO` directly to `/segment/ocr` to fetch document classifications, avoiding a redundant multipart upload.
  - Extracted basic `documentType` and `documentRole` from the segmentation payload to keep the changes minimal, while preparing the structures for future Nomenclator metadata extraction.
  - Cleaned up obsolete legacy Classification clients, configurations, and WireMock data.

## Pending Integrations / Next Steps

The following AI microservices still need their integrations reviewed and adapted according to the new specifications in `docs/ai-services.md`:

1. **Extraction Service (Module 3)**
   - *Note: `ExtractionServiceClient` was partially updated to receive `OcrResponseDTO`. The response side (`DocumentExtraction`, `StandardFields`, etc.) and the `/extract` endpoints might still need to be verified against the new `ai-services.md` specification.*
2. **LLM Service (Module 2)**
   - Verify models (`Message`, `CompleteRequest`, `CompleteResponse`) and the `/llm/complete` endpoint.
3. **Image Service**
   - The image service is now mostly consumed directly by the OCR service via `/enrich`, but if the backend needs to directly call `/detect` or `/classify/ci`, verify the integration.

## Context Note for Tomorrow
When resuming work, review this file and `docs/ai-services.md` to pick up the next microservice integration (e.g., Extraction Service or LLM Service).