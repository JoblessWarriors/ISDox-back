package com.isdox.back.clients.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "clients.ai-service")
@Data
public class AiServiceClientConfig {
    private String baseUrl;
    private boolean mockEnabled;
    private Map<String, String> paths;
}
