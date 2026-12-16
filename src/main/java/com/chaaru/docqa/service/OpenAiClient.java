package com.chaaru.docqa.service;

import com.chaaru.docqa.config.AiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Minimal client for OpenAI-compatible {@code /embeddings} and {@code /chat/completions}
 * endpoints. Only constructed when {@code AI_API_KEY} is set; the app never calls
 * the network in its default offline mode.
 */
public class OpenAiClient {

    private final AiProperties props;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public OpenAiClient(AiProperties props) {
        this.props = props;
    }

    public float[] embed(String text) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", props.embeddingModel());
        body.put("input", text);
        JsonNode data = post("/embeddings", body).path("data").path(0).path("embedding");
        float[] vector = new float[data.size()];
        for (int i = 0; i < data.size(); i++) {
            vector[i] = (float) data.get(i).asDouble();
        }
        LocalHashingEmbeddingService.normalize(vector);
        return vector;
    }

    public String chat(String systemPrompt, String userPrompt) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", props.chatModel());
        body.put("temperature", 0.2);
        ArrayNode messages = body.putArray("messages");
        messages.addObject().put("role", "system").put("content", systemPrompt);
        messages.addObject().put("role", "user").put("content", userPrompt);
        return post("/chat/completions", body)
                .path("choices").path(0).path("message").path("content").asText();
    }

    private JsonNode post(String path, ObjectNode body) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(props.baseUrl().replaceAll("/+$", "") + path))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + props.apiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IllegalStateException("AI provider returned HTTP " + response.statusCode());
            }
            return mapper.readTree(response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("AI provider call interrupted", e);
        } catch (Exception e) {
            throw new IllegalStateException("AI provider call failed: " + e.getMessage(), e);
        }
    }
}
