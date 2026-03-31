package com.isdox.back.clients.classification;

import com.isdox.back.clients.classification.dto.ClassificationResponseDTO;
import com.isdox.back.clients.classification.config.ClassificationServiceConfig;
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
public class ClassificationServiceClient {

    private final RestClient restClient;
    private final ClassificationServiceConfig config;

    public ClassificationServiceClient(RestClient.Builder restClientBuilder, ClassificationServiceConfig config) {
        String baseUrl = config.isMockEnabled() ? MockServerManager.MOCK_SERVER_URL : config.getBaseUrl();
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.config = config;
    }

    public ClassificationResponseDTO classifyDocument(MultipartFile file) {
        log.info("Requesting document classification for: {}", file.getOriginalFilename());

        return restClient.post()
                .uri(config.getProcessPath())
                .accept(MediaType.APPLICATION_JSON)
                .body(createMultipartBody(file))
                .retrieve()
                .body(ClassificationResponseDTO.class);
    }

    private MultiValueMap<String, ?> createMultipartBody(MultipartFile file) {
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", file.getResource());
        return builder.build();
    }
}
