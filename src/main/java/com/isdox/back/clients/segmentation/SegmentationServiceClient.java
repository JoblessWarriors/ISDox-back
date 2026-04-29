package com.isdox.back.clients.segmentation;

import com.isdox.back.clients.segmentation.dto.SegmentationResponseDTO;
import com.isdox.back.clients.segmentation.config.SegmentationServiceConfig;
import com.isdox.back.clients.ocr.dto.OcrResponseDTO;
import com.isdox.back.clients.mock.MockServerManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@Slf4j
public class SegmentationServiceClient {

    private final RestClient restClient;
    private final SegmentationServiceConfig config;

    public SegmentationServiceClient(RestClient.Builder restClientBuilder, SegmentationServiceConfig config) {
        String baseUrl = config.isMockEnabled() ? MockServerManager.MOCK_SERVER_URL : config.getBaseUrl();
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.config = config;
    }

    public SegmentationResponseDTO segmentDocument(OcrResponseDTO ocrResponse) {
        log.info("Requesting document segmentation");

        return restClient.post()
                .uri(config.getProcessPath())
                .accept(MediaType.APPLICATION_JSON)
                .contentType(MediaType.APPLICATION_JSON)
                .body(ocrResponse)
                .retrieve()
                .body(SegmentationResponseDTO.class);
    }
}
