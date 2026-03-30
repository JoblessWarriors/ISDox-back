package com.isdox.back.clients.extraction;

import com.isdox.back.clients.extraction.dto.MetadataExtractionRequestDTO;
import com.isdox.back.clients.extraction.dto.MetadataExtractionResponseDTO;
import com.isdox.back.clients.extraction.config.ExtractionServiceConfig;
import com.isdox.back.clients.mock.MockServerManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@Slf4j
public class ExtractionServiceClient {

    private final RestClient restClient;
    private final ExtractionServiceConfig config;

    public ExtractionServiceClient(RestClient.Builder restClientBuilder, ExtractionServiceConfig config) {
        String baseUrl = config.isMockEnabled() ? MockServerManager.MOCK_SERVER_URL : config.getBaseUrl();
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.config = config;
    }

    public MetadataExtractionResponseDTO extractMetadata(MetadataExtractionRequestDTO request) {
        log.info("Requesting metadata extraction");

        return restClient.post()
                .uri(config.getProcessPath())
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(MetadataExtractionResponseDTO.class);
    }
}
