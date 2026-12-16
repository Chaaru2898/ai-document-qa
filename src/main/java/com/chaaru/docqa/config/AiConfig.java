package com.chaaru.docqa.config;

import com.chaaru.docqa.service.EmbeddingService;
import com.chaaru.docqa.service.LocalHashingEmbeddingService;
import com.chaaru.docqa.service.OpenAiClient;
import com.chaaru.docqa.service.OpenAiEmbeddingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    public EmbeddingService embeddingService(AiProperties props) {
        if (props.providerEnabled()) {
            log.info("AI provider enabled: embeddings={}, chat={}", props.embeddingModel(), props.chatModel());
            return new OpenAiEmbeddingService(new OpenAiClient(props), props);
        }
        log.info("No AI_API_KEY set: using offline local embeddings + extractive answers");
        return new LocalHashingEmbeddingService();
    }

    /** Empty unless a provider key is configured; used for LLM answer synthesis. */
    @Bean
    public java.util.Optional<OpenAiClient> openAiClient(AiProperties props) {
        return props.providerEnabled()
                ? java.util.Optional.of(new OpenAiClient(props))
                : java.util.Optional.empty();
    }
}
