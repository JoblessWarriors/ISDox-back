package com.isdox.back.clients.ocr;

import com.isdox.back.clients.ocr.dto.OcrDocumentResponseDTO;
import com.isdox.back.clients.ocr.dto.OcrImageResponseDTO;
import com.isdox.back.clients.ocr.config.OcrServiceConfig;
import com.isdox.back.clients.mock.MockServerManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

@Service
@Slf4j
public class OcrServiceClient {

    private static final String PREPROCESS_PARAM = "preprocess";
    private static final String PREPROCESS_VALUE = "true";
    private static final String LANG_PARAM = "lang";
    private static final String LANG_VALUE = "ro";
    private static final String FILE_PART_NAME = "file";

    private final RestClient restClient;
    private final OcrServiceConfig config;

    public OcrServiceClient(RestClient.Builder restClientBuilder, OcrServiceConfig config) {
        String baseUrl = config.isMockEnabled() ? MockServerManager.MOCK_SERVER_URL : config.getBaseUrl();
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.config = config;
    }

    public OcrImageResponseDTO performImageOcr(MultipartFile file) {
        log.info("Requesting OCR Image processing for: {}", file.getOriginalFilename());

        return restClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path(config.getProcessImagePath())
                        .queryParam(PREPROCESS_PARAM, PREPROCESS_VALUE)
                        .queryParam(LANG_PARAM, LANG_VALUE)
                        .build())
                .accept(MediaType.APPLICATION_JSON)
                .body(createMultipartBody(file))
                .retrieve()
                .body(OcrImageResponseDTO.class);
    }

    public OcrDocumentResponseDTO performDocumentOcr(MultipartFile file) {
        log.info("Requesting OCR Document processing for: {}", file.getOriginalFilename());

        return restClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path(config.getProcessDocumentPath())
                        .queryParam(PREPROCESS_PARAM, PREPROCESS_VALUE)
                        .queryParam(LANG_PARAM, LANG_VALUE)
                        .build())
                .accept(MediaType.APPLICATION_JSON)
                .body(createMultipartBody(file))
                .retrieve()
                .body(OcrDocumentResponseDTO.class);
    }

    private MultiValueMap<String, ?> createMultipartBody(MultipartFile file) {
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part(FILE_PART_NAME, file.getResource());
        return builder.build();
    }
}
