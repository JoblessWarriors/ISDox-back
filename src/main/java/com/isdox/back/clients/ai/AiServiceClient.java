package com.isdox.back.clients.ai;

import com.isdox.back.clients.ai.config.AiServiceClientConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "clients.ai-service.mock-enabled", havingValue = "false")
public class AiServiceClient implements AiService {

    private final RestClient aiRestClient;
    private final AiServiceClientConfig aiServiceClientConfig;

    @Override
    public void processDocument(String fileKey) {
        String path = aiServiceClientConfig.getPaths().get("process-document");
        log.info("Calling AI Service to process document at path: {} with fileKey: {}", path, fileKey);
    }
}
