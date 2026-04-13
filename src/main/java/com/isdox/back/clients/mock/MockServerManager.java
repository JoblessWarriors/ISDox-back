package com.isdox.back.clients.mock;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.isdox.back.clients.classification.config.ClassificationServiceConfig;
import com.isdox.back.clients.extraction.config.ExtractionServiceConfig;
import com.isdox.back.clients.llm.config.LlmServiceConfig;
import com.isdox.back.clients.ocr.config.OcrServiceConfig;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.util.FileCopyUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
@RequiredArgsConstructor
@Slf4j
public class MockServerManager {

    private static final int MOCK_PORT = 8089;
    private static final String MOCK_DIR_CLASSPATH = "wiremock";
    public static final String MOCK_SERVER_URL = "http://localhost:" + MOCK_PORT;

    private final OcrServiceConfig ocrConfig;
    private final ExtractionServiceConfig extractionConfig;
    private final ClassificationServiceConfig classificationConfig;
    private final LlmServiceConfig llmConfig;

    private WireMockServer wireMockServer;

    @EventListener(ApplicationReadyEvent.class)
    public void startMockServerIfNeeded() {
        if (ocrConfig.isMockEnabled() || extractionConfig.isMockEnabled() || classificationConfig.isMockEnabled() || llmConfig.isMockEnabled()) {
            log.info("Starting Embedded WireMock Server for AI Services on port {}", MOCK_PORT);
            
            try {
                Path tempDir = extractWireMockFilesToTempDir();
                
                wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig()
                        .port(MOCK_PORT)
                        .withRootDirectory(tempDir.toAbsolutePath().toString()));
                
                wireMockServer.start();
                log.info("WireMock Server started successfully using temp directory: {}", tempDir);
            } catch (IOException e) {
                log.error("Failed to start WireMock Server due to file extraction error", e);
            }
        } else {
            log.info("All Service mocks are disabled. WireMock will not be started.");
        }
    }

    @SuppressWarnings("ResultOfMethodCallIgnored")
    private Path extractWireMockFilesToTempDir() throws IOException {
        Path tempBaseDir = Files.createTempDirectory("wiremock-");
        File tempBaseDirFile = tempBaseDir.toFile();
        tempBaseDirFile.deleteOnExit();

        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath*:" + MOCK_DIR_CLASSPATH + "/**/*");

        for (Resource resource : resources) {
            if (resource.isReadable()) {
                String path = resource.getURL().getPath();
                int wiremockIndex = path.indexOf(MOCK_DIR_CLASSPATH + "/");
                if (wiremockIndex != -1) {
                    String relativePath = path.substring(wiremockIndex + MOCK_DIR_CLASSPATH.length() + 1);
                    File targetFile = new File(tempBaseDirFile, relativePath);
                    targetFile.getParentFile().mkdirs();
                    FileCopyUtils.copy(resource.getInputStream(), Files.newOutputStream(targetFile.toPath()));
                }
            }
        }
        return tempBaseDir;
    }

    @PreDestroy
    public void stopMockServer() {
        if (wireMockServer != null && wireMockServer.isRunning()) {
            log.info("Stopping Embedded WireMock Server...");
            wireMockServer.stop();
        }
    }
}
