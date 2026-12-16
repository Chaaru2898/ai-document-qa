package com.chaaru.docqa.service;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Offline embedding: TF-weighted feature hashing into a fixed-size vector.
 *
 * <p>Each meaningful token (and adjacent token pair, which captures short phrases)
 * is hashed into one of {@value #DIMENSIONS} buckets with a sublinear term-frequency
 * weight, then the vector is L2-normalized. Cosine similarity between a question
 * vector and a chunk vector then ranks chunks by shared vocabulary — no network,
 * no API key, deterministic. It is <em>not</em> a neural embedding: it matches
 * words/phrases, not deep meaning. Set {@code AI_API_KEY} for provider embeddings.
 */
public class LocalHashingEmbeddingService implements EmbeddingService {

    public static final int DIMENSIONS = 512;

    static final Set<String> STOPWORDS = Set.of(
            "the", "a", "an", "and", "or", "of", "to", "in", "is", "are", "was", "were",
            "what", "which", "who", "when", "where", "why", "how", "does", "do", "did",
            "for", "on", "with", "as", "at", "by", "from", "that", "this", "it", "its",
            "be", "been", "has", "have", "had", "can", "could", "should", "would", "will",
            "about", "into", "than", "then", "there", "their", "they", "them", "he", "she",
            "we", "you", "i", "me", "my", "our", "your", "his", "her", "not", "no", "yes",
            "if", "but", "so", "such", "also", "more", "most", "other", "some", "any");

    @Override
    public float[] embed(String text) {
        Map<String, Integer> counts = new HashMap<>();
        String[] tokens = tokenize(text);
        String previous = null;
        for (String token : tokens) {
            if (STOPWORDS.contains(token)) {
                previous = null;
                continue;
            }
            counts.merge(token, 1, Integer::sum);
            if (previous != null) {
                counts.merge(previous + " " + token, 1, Integer::sum);
            }
            previous = token;
        }
        float[] vector = new float[DIMENSIONS];
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            double weight = 1.0 + Math.log(entry.getValue()); // sublinear TF
            if (entry.getKey().contains(" ")) {
                weight *= 1.5; // phrase matches count extra
            }
            int bucket = Math.floorMod(entry.getKey().hashCode(), DIMENSIONS);
            vector[bucket] += (float) weight;
        }
        normalize(vector);
        return vector;
    }

    static String[] tokenize(String text) {
        if (text == null || text.isBlank()) {
            return new String[0];
        }
        return text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9 ]+", " ")
                .trim()
                .split("\\s+");
    }

    static void normalize(float[] vector) {
        double norm = 0;
        for (float v : vector) {
            norm += (double) v * v;
        }
        norm = Math.sqrt(norm);
        if (norm > 0) {
            for (int i = 0; i < vector.length; i++) {
                vector[i] = (float) (vector[i] / norm);
            }
        }
    }

    @Override
    public String modelName() {
        return "local-tf-hash-" + DIMENSIONS;
    }
}
