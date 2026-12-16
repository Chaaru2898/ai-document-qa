package com.chaaru.docqa.service;

import com.chaaru.docqa.model.ChunkEntity;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/** Ranks a document's chunks against a question vector by cosine similarity. */
@Service
public class RetrievalService {

    public record ScoredChunk(ChunkEntity chunk, double score) {
    }

    private final ObjectMapper mapper = new ObjectMapper();

    public List<ScoredChunk> topK(List<ChunkEntity> chunks, float[] questionVector, int k) {
        return chunks.stream()
                .map(chunk -> new ScoredChunk(chunk, cosine(questionVector, parse(chunk.getEmbeddingJson()))))
                .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed())
                .limit(k)
                .toList();
    }

    public static double cosine(float[] a, float[] b) {
        if (a.length != b.length) {
            throw new IllegalStateException(
                    "Embedding dimension mismatch (" + a.length + " vs " + b.length
                            + "). The document was embedded with a different model; please re-upload it.");
        }
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }
        if (normA == 0 || normB == 0) {
            return 0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    public String toJson(float[] vector) {
        try {
            return mapper.writeValueAsString(vector);
        } catch (Exception e) {
            throw new IllegalStateException("Could not serialize embedding", e);
        }
    }

    public float[] parse(String json) {
        try {
            List<Double> values = mapper.readValue(json, new TypeReference<>() {
            });
            float[] vector = new float[values.size()];
            for (int i = 0; i < values.size(); i++) {
                vector[i] = values.get(i).floatValue();
            }
            return vector;
        } catch (Exception e) {
            throw new IllegalStateException("Could not parse stored embedding", e);
        }
    }
}
