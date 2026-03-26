package com.isdox.back.clients.ai;

import com.isdox.back.clients.ai.config.AiServiceClientConfig;
import com.isdox.back.clients.ai.dto.AiProcessingResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "clients.ai-service.mock-enabled", havingValue = "false")
public class AiServiceClient implements AiService {

    private final RestClient aiRestClient;
    private final AiServiceClientConfig aiServiceClientConfig;

    @Override
    public AiProcessingResult processDocumentAndExtractData(MultipartFile file) {
        log.info("Calling AI Service to process document");
        return null;
    }
}
