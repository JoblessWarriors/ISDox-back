package com.isdox.back.clients.extraction.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "clients.extraction")
@Data
public class ExtractionServiceConfig {
    private String baseUrl;
    private boolean mockEnabled;
    private String processPath;
}
