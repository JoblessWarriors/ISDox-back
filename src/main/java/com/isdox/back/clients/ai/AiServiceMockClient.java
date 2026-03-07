package com.isdox.back.clients.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@ConditionalOnProperty(name = "clients.ai-service.mock-enabled", havingValue = "true", matchIfMissing = true)
public class AiServiceMockClient implements AiService {

    @Override
    public void processDocument(String fileKey) {
        log.info("Mocking AI Service call to process document with fileKey: {}", fileKey);
    }
}
