package com.chaaru.docqa;

import com.chaaru.docqa.model.ChunkEntity;
import com.chaaru.docqa.service.LocalHashingEmbeddingService;
import com.chaaru.docqa.service.RetrievalService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmbeddingRetrievalTest {

    private final LocalHashingEmbeddingService embeddings = new LocalHashingEmbeddingService();
    private final RetrievalService retrieval = new RetrievalService();

    @Test
    void similarTextScoresHigherThanUnrelatedText() {
        float[] question = embeddings.embed("What is the refund policy for damaged items?");
        float[] relevant = embeddings.embed(
                "Our refund policy allows returns of damaged items within 30 days for a full refund.");
        float[] unrelated = embeddings.embed(
                "The office kitchen is cleaned every Friday afternoon by the facilities team.");
        assertTrue(RetrievalService.cosine(question, relevant)
                > RetrievalService.cosine(question, unrelated));
    }

    @Test
    void embeddingIsDeterministicAndNormalized() {
        float[] a = embeddings.embed("Spring Boot microservices on Kubernetes");
        float[] b = embeddings.embed("Spring Boot microservices on Kubernetes");
        assertEquals(LocalHashingEmbeddingService.DIMENSIONS, a.length);
        double norm = 0;
        for (int i = 0; i < a.length; i++) {
            assertEquals(a[i], b[i], 0.0001);
            norm += (double) a[i] * a[i];
        }
        assertEquals(1.0, Math.sqrt(norm), 0.001);
    }

    @Test
    void retrievalRanksMostRelevantChunkFirst() {
        List<ChunkEntity> chunks = List.of(
                chunk(0, "Parking permits are issued by the security desk on the ground floor."),
                chunk(1, "Employees receive 20 days of paid vacation per year, accrued monthly."),
                chunk(2, "The cafeteria serves lunch from 11am to 2pm on weekdays."));
        float[] question = embeddings.embed("How many vacation days do employees get?");
        List<RetrievalService.ScoredChunk> top = retrieval.topK(chunks, question, 2);
        assertEquals(2, top.size());
        assertEquals(1, top.get(0).chunk().getChunkIndex());
        assertTrue(top.get(0).score() > top.get(1).score());
    }

    private ChunkEntity chunk(int index, String text) {
        return new ChunkEntity(index, text, retrieval.toJson(embeddings.embed(text)));
    }
}
