package com.chaaru.docqa.service;

/**
 * Turns text into a numeric vector so chunks and questions can be compared
 * by cosine similarity.
 *
 * <p>Two implementations:
 * <ul>
 *   <li>{@link LocalHashingEmbeddingService} — default, fully offline, no API key.
 *       TF-weighted feature hashing; good keyword/semantic-overlap matching.</li>
 *   <li>{@link OpenAiEmbeddingService} — used only when {@code AI_API_KEY} is set;
 *       calls an OpenAI-compatible {@code /embeddings} endpoint for true semantic vectors.</li>
 * </ul>
 */
public interface EmbeddingService {

    float[] embed(String text);

    /** Identifier stored on each document, e.g. "local-tf-hash-512" or the provider model name. */
    String modelName();
}
