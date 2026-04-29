package com.isdox.back.clients.llm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "clients.llm")
@Data
public class LlmServiceConfig {
    private String baseUrl;
    private boolean mockEnabled;
    private String llmPath;
}
