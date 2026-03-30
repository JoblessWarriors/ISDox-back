package com.isdox.back.clients.ocr.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "clients.ocr")
@Data
public class OcrServiceConfig {
    private String baseUrl;
    private boolean mockEnabled;
    private String processImagePath;
    private String processDocumentPath;
    private List<String> imageExtensions;
}
