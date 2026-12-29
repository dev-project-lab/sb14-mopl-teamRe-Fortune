package com.sprint.mopl.common.config;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@ConditionalOnProperty(name = "mopl.image.storage", havingValue = "local", matchIfMissing = true)
public class LocalImageConfig implements WebMvcConfigurer {

    private final Path root;

    public LocalImageConfig(@Value("${mopl.image.local-dir:images}") Path root) {
        this.root = root;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = root.toAbsolutePath().toUri().toString();
        registry.addResourceHandler("/images/**")
            .addResourceLocations(location.endsWith("/") ? location : location + "/");
    }
}
