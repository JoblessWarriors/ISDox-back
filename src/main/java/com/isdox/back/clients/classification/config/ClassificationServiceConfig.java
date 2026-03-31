package com.isdox.back.clients.classification.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "clients.classification")
@Data
public class ClassificationServiceConfig {
    private String baseUrl;
    private boolean mockEnabled;
    private String processPath;
}
