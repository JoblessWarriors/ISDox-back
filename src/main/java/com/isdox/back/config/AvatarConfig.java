package com.isdox.back.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

@Configuration
@Getter
public class AvatarConfig {

    @Value("${app.avatar.allowed-content-types}")
    private Set<String> allowedContentTypes;

    @Value("${app.avatar.max-file-size}")
    private long maxFileSize;
}
