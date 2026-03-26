package com.isdox.back.clients.ai;

import com.isdox.back.clients.ai.dto.AiProcessingResult;
import com.isdox.back.clients.ai.dto.OcrBoundingBoxDTO;
import com.isdox.back.clients.ai.dto.OcrDocumentResponseDTO;
import com.isdox.back.clients.ai.dto.OcrImageResponseDTO;
import com.isdox.back.clients.ai.dto.OcrPageDTO;
import com.isdox.back.clients.ai.dto.ClassificationResponseDTO;
import com.isdox.back.clients.ai.dto.MetadataExtractionResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Slf4j
@ConditionalOnProperty(name = "clients.ai-service.mock-enabled", havingValue = "true", matchIfMissing = true)
public class AiServiceMockClient implements AiService {

    private static final List<String> IMAGE_EXTENSIONS = List.of("jpg", "png", "webp", "bmp", "tiff");
    private static final String DUMMY_TEXT = "Către,\nPrimarul Municipiului Timişoara\n:\nCERERE\nPENTRU EMITEREA AUTORIZATIEI DE CONSTRUIRE / DESFIINTARE";

    @Override
    public AiProcessingResult processDocumentAndExtractData(MultipartFile file) {
        log.info("Mocking AI Service orchestration for file: {}", file.getOriginalFilename());
        
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        String filename = file.getOriginalFilename();
        String extension = getExtension(filename);
        
        String extractedText;
        Integer pageCount = 1;

        if (extension != null && IMAGE_EXTENSIONS.contains(extension)) {
            log.info("Mocking OCR Image processing (/ocr/process)");
            OcrImageResponseDTO imageResponse = getMockImageResponse(filename);
            extractedText = imageResponse.text();
        } else {
            log.info("Mocking OCR Document processing (/document/process)");
            OcrDocumentResponseDTO docResponse = getMockDocumentResponse(filename, extension);
            extractedText = docResponse.fullText();
            pageCount = docResponse.totalPages();
        }

        log.info("Mocking Classification (/document/classify)");
        ClassificationResponseDTO classification = getMockClassification();

        log.info("Mocking Metadata Extraction (/document/extract-metadata)");
        MetadataExtractionResponseDTO metadata = getMockMetadata();

        log.info("Mocking Bounding Boxes separation (/document/bounding-boxes)");
        List<OcrBoundingBoxDTO> predefinedTextBoxes = getMockPredefinedTextBoxes();
        List<OcrBoundingBoxDTO> citizenTextBoxes = getMockCitizenTextBoxes();

        return new AiProcessingResult(
                extractedText,
                pageCount,
                classification.documentType(),
                classification.documentRole(),
                metadata.data(),
                predefinedTextBoxes,
                citizenTextBoxes
        );
    }

    private List<OcrBoundingBoxDTO> getMockPredefinedTextBoxes() {
        return List.of(
                new OcrBoundingBoxDTO("Către", 0.99, List.of(List.of(10, 10), List.of(50, 10), List.of(50, 20), List.of(10, 20))),
                new OcrBoundingBoxDTO("CERERE", 0.99, List.of(List.of(159, 80), List.of(220, 84), List.of(218, 110), List.of(157, 106)))
        );
    }

    private List<OcrBoundingBoxDTO> getMockCitizenTextBoxes() {
        return List.of(
                new OcrBoundingBoxDTO("HERBAI LILIANA - DANIELA", 0.98, List.of(List.of(100, 200), List.of(300, 200), List.of(300, 220), List.of(100, 220)))
        );
    }

    private String getExtension(String filename) {
        if (filename == null) return null;
        int dotIndex = filename.lastIndexOf(".");
        return dotIndex > 0 ? filename.substring(dotIndex + 1).toLowerCase() : null;
    }

    private OcrImageResponseDTO getMockImageResponse(String filename) {
        return new OcrImageResponseDTO(
                DUMMY_TEXT,
                List.of(new OcrBoundingBoxDTO("CERERE", 0.99, List.of(List.of(159, 80), List.of(220, 84), List.of(218, 110), List.of(157, 106)))),
                Map.of("filename", Objects.requireNonNullElse(filename, "image.jpg"), "content_type", "image/jpeg", "preprocessed", true, "num_boxes", 67, "lang", "ro"),
                118131.14
        );
    }

    private OcrDocumentResponseDTO getMockDocumentResponse(String filename, String extension) {
        OcrPageDTO mockPage = new OcrPageDTO(
                1,
                DUMMY_TEXT,
                0.98,
                extension != null ? extension : "pdf",
                Collections.emptyList(),
                Collections.emptyList(),
                120000.50
        );

        return new OcrDocumentResponseDTO(
                Objects.requireNonNullElse(filename, "document.pdf"),
                extension != null ? extension : "pdf",
                1,
                List.of(mockPage),
                DUMMY_TEXT,
                Collections.emptyList(),
                Map.of("author", "Fabricadeproiecte"),
                0.98,
                120000.50
        );
    }

    private ClassificationResponseDTO getMockClassification() {
        return new ClassificationResponseDTO("CERERE_AUTORIZATIE", "REQUEST", 0.95);
    }

    private MetadataExtractionResponseDTO getMockMetadata() {
        return new MetadataExtractionResponseDTO(
                Map.of(
                        "nume", "HERBAI LILIANA - DANIELA",
                        "cnp", "21681217210010112"
                )
        );
    }
}
