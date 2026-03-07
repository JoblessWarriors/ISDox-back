package com.isdox.back.config;

import com.isdox.back.clients.ai.config.AiServiceClientConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@RequiredArgsConstructor
public class WebClientConfig {

    private final AiServiceClientConfig aiServiceClientConfig;

    @Bean
    public RestClient aiRestClient(RestClient.Builder builder) {
        return builder
                .baseUrl(aiServiceClientConfig.getBaseUrl())
                .build();
    }
}
