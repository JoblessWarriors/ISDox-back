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
    
    private final org.springframework.core.env.Environment environment;

    @Bean
    public RestClientCustomizer restTemplateCustomizer() {
        return builder -> {
            log.info("Customizing auto-configured RestClient.Builder to use RestTemplate defaults for multipart support and environment interceptor");
            RestTemplate restTemplate = new RestTemplate();
            
            builder.requestFactory(restTemplate.getRequestFactory());
            builder.messageConverters(converters -> {
                converters.clear();
                converters.addAll(restTemplate.getMessageConverters());
            });
            
            builder.requestInterceptor((request, body, execution) -> {
                String envHeader = "dev";
                String[] activeProfiles = environment.getActiveProfiles();
                if (activeProfiles != null && activeProfiles.length > 0) {
                    for (String profile : activeProfiles) {
                        if ("prod".equalsIgnoreCase(profile)) {
                            envHeader = "prod";
                            break;
                        }
                    }
                }
                
                log.debug("Injecting X-Environment: {} into client request to: {}", envHeader, request.getURI());
                request.getHeaders().add("X-Environment", envHeader);
                return execution.execute(request, body);
            });
        };
    }
}
