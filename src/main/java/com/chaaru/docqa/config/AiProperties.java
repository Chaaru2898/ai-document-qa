package com.chaaru.docqa.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ai")
public record AiProperties(String apiKey, String baseUrl, String embeddingModel, String chatModel) {

    public boolean providerEnabled() {
        return apiKey != null && !apiKey.isBlank();
    }
}
