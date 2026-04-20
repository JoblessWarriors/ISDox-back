package com.isdox.back.clients.segmentation.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "clients.segmentation")
@Getter
@Setter
public class SegmentationServiceConfig {
    private String baseUrl;
    private String processPath;
    private boolean mockEnabled;
}
