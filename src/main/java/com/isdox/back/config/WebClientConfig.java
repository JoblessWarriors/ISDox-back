package com.isdox.back.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class WebClientConfig {

    @Bean
    public RestClientCustomizer restTemplateCustomizer() {
        return builder -> {
            log.info("Customizing auto-configured RestClient.Builder to use RestTemplate defaults for multipart support");
            RestTemplate restTemplate = new RestTemplate();
            
            builder.requestFactory(restTemplate.getRequestFactory());
            builder.messageConverters(converters -> {
                converters.clear();
                converters.addAll(restTemplate.getMessageConverters());
            });
        };
    }
}

