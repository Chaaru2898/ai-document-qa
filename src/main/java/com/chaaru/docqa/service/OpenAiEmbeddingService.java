package com.chaaru.docqa.service;

import com.chaaru.docqa.config.AiProperties;

/** Provider-backed embeddings (OpenAI-compatible). Active only when AI_API_KEY is set. */
public class OpenAiEmbeddingService implements EmbeddingService {

    private final OpenAiClient client;
    private final String model;

    public OpenAiEmbeddingService(OpenAiClient client, AiProperties props) {
        this.client = client;
        this.model = props.embeddingModel();
    }

    @Override
    public float[] embed(String text) {
        return client.embed(text);
    }

    @Override
    public String modelName() {
        return model;
    }
}
