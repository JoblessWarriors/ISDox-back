package com.isdox.back.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "app.document")
@Data
public class DocumentConfig {
    private List<String> supportedExtensions;
}
