package com.isdox.back.clients.mock;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.isdox.back.clients.classification.config.ClassificationServiceConfig;
import com.isdox.back.clients.extraction.config.ExtractionServiceConfig;
import com.isdox.back.clients.ocr.config.OcrServiceConfig;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MockServerManager {

    private static final int MOCK_PORT = 8089;
    private static final String MOCK_DIR = "wiremock";
    public static final String MOCK_SERVER_URL = "http://localhost:" + MOCK_PORT;

    private final OcrServiceConfig ocrConfig;
    private final ExtractionServiceConfig extractionConfig;
    private final ClassificationServiceConfig classificationConfig;

    private WireMockServer wireMockServer;

    @EventListener(ApplicationReadyEvent.class)
    public void startMockServerIfNeeded() {
        if (ocrConfig.isMockEnabled() || extractionConfig.isMockEnabled() || classificationConfig.isMockEnabled()) {
            log.info("Starting Embedded WireMock Server for AI Services on port {}", MOCK_PORT);
            
            wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig()
                    .port(MOCK_PORT)
                    .usingFilesUnderClasspath(MOCK_DIR));
            
            wireMockServer.start();
            log.info("WireMock Server started successfully.");
        } else {
            log.info("All Service mocks are disabled. WireMock will not be started.");
        }
    }

    @PreDestroy
    public void stopMockServer() {
        if (wireMockServer != null && wireMockServer.isRunning()) {
            log.info("Stopping Embedded WireMock Server...");
            wireMockServer.stop();
        }
    }
}
