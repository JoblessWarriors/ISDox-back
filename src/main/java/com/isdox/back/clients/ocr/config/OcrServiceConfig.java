package com.isdox.back.clients.ocr.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "clients.ocr")
@Data
public class OcrServiceConfig {
    private String baseUrl;
    private boolean mockEnabled;
    private String processPath;
}
