package com.chaaru.docqa;

import com.chaaru.docqa.model.ChunkEntity;
import com.chaaru.docqa.service.AnswerService;
import com.chaaru.docqa.service.RetrievalService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnswerServiceTest {

    private final AnswerService answers = new AnswerService(Optional.empty());

    @Test
    void extractiveAnswerQuotesBestMatchingSentence() {
        ChunkEntity chunk = new ChunkEntity(0,
                "The warranty covers manufacturing defects for two years from the purchase date. "
                        + "Accidental damage is not covered by the standard warranty plan.",
                "[]");
        AnswerService.Answer answer = answers.answer(
                "How long does the warranty cover defects?",
                List.of(new RetrievalService.ScoredChunk(chunk, 0.42)));
        assertEquals("extractive", answer.mode());
        assertTrue(answer.text().contains("two years"), answer.text());
    }

    @Test
    void noRelevantChunksGivesHonestNoAnswer() {
        AnswerService.Answer answer = answers.answer("Anything about rockets?", List.of());
        assertTrue(answer.text().contains("couldn't find"));
    }

    @Test
    void citationsCarryChunkIndexScoreAndExcerpt() {
        ChunkEntity chunk = new ChunkEntity(3, "Refunds take 5 to 10 business days to appear.", "[]");
        var citations = answers.citations(List.of(new RetrievalService.ScoredChunk(chunk, 0.5)));
        assertEquals(1, citations.size());
        assertEquals(3, citations.get(0).chunkIndex());
        assertEquals(0.5, citations.get(0).score());
        assertTrue(citations.get(0).excerpt().contains("Refunds"));
    }
}
