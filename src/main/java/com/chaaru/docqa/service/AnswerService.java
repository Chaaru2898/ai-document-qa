package com.chaaru.docqa.service;

import com.chaaru.docqa.dto.Dtos;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Builds an answer from retrieved chunks.
 *
 * <p>Default (offline): <b>extractive</b> — pick the sentences from the top chunks
 * that best match the question. Every claim in the answer is a direct quote from
 * the document, and citations point at the source chunks.
 *
 * <p>With {@code AI_API_KEY} set: the retrieved chunks are sent as context to an
 * OpenAI-compatible chat model, which synthesizes an answer grounded in them.
 * The response's {@code answerMode} field always says which path produced it.
 */
@Service
public class AnswerService {

    public record Answer(String text, String mode) {
    }

    private final Optional<OpenAiClient> chatClient;

    public AnswerService(Optional<OpenAiClient> chatClient) {
        this.chatClient = chatClient;
    }

    public Answer answer(String question, List<RetrievalService.ScoredChunk> topChunks) {
        if (topChunks.isEmpty() || topChunks.get(0).score() <= 0) {
            return new Answer("I couldn't find anything in this document that answers that question.",
                    chatClient.isPresent() ? "llm" : "extractive");
        }
        if (chatClient.isPresent()) {
            StringBuilder context = new StringBuilder();
            for (RetrievalService.ScoredChunk scored : topChunks) {
                context.append("[chunk ").append(scored.chunk().getChunkIndex()).append("] ")
                        .append(scored.chunk().getText()).append("\n\n");
            }
            String text = chatClient.get().chat(
                    "You answer questions using ONLY the provided document excerpts. "
                            + "Cite excerpts like [chunk N]. If the excerpts don't contain the answer, say so.",
                    "Document excerpts:\n\n" + context + "Question: " + question);
            return new Answer(text.strip(), "llm");
        }
        return new Answer(extractive(question, topChunks), "extractive");
    }

    /** Best-matching sentences across the top chunks, in document order. */
    String extractive(String question, List<RetrievalService.ScoredChunk> topChunks) {
        Set<String> questionTerms = new LinkedHashSet<>();
        for (String token : LocalHashingEmbeddingService.tokenize(question)) {
            if (!LocalHashingEmbeddingService.STOPWORDS.contains(token)) {
                questionTerms.add(token);
            }
        }
        record ScoredSentence(String sentence, double score, double overlap, int order) {
        }
        List<ScoredSentence> sentences = new ArrayList<>();
        int order = 0;
        for (RetrievalService.ScoredChunk scored : topChunks) {
            for (String sentence : splitSentences(scored.chunk().getText())) {
                double overlap = 0;
                for (String token : LocalHashingEmbeddingService.tokenize(sentence)) {
                    if (questionTerms.contains(token)) {
                        overlap++;
                    }
                }
                double score = scored.score() + overlap * 0.15;
                sentences.add(new ScoredSentence(sentence, score, overlap, order++));
            }
        }
        // Prefer sentences that actually share terms with the question;
        // fall back to chunk-score ranking only if none do.
        List<ScoredSentence> matching = sentences.stream()
                .filter(s -> s.overlap() > 0)
                .toList();
        List<ScoredSentence> pool = matching.isEmpty() ? sentences : matching;
        List<ScoredSentence> best = pool.stream()
                .sorted(Comparator.comparingDouble(ScoredSentence::score).reversed())
                .limit(3)
                .sorted(Comparator.comparingInt(ScoredSentence::order))
                .toList();
        StringBuilder answer = new StringBuilder();
        Set<String> seen = new LinkedHashSet<>();
        for (ScoredSentence s : best) {
            if (seen.add(s.sentence())) {
                if (!answer.isEmpty()) {
                    answer.append(' ');
                }
                answer.append(s.sentence());
            }
        }
        return answer.toString();
    }

    static List<String> splitSentences(String text) {
        List<String> sentences = new ArrayList<>();
        for (String part : text.replaceAll("\\s+", " ").split("(?<=[.!?])\\s+")) {
            String sentence = part.trim();
            if (sentence.length() >= 20) {
                sentences.add(sentence);
            }
        }
        if (sentences.isEmpty() && !text.isBlank()) {
            sentences.add(text.trim());
        }
        return sentences;
    }

    public List<Dtos.Citation> citations(List<RetrievalService.ScoredChunk> topChunks) {
        return topChunks.stream()
                .map(scored -> new Dtos.Citation(
                        scored.chunk().getChunkIndex(),
                        Math.round(scored.score() * 1000.0) / 1000.0,
                        excerpt(scored.chunk().getText())))
                .toList();
    }

    private String excerpt(String text) {
        String flat = text.replaceAll("\\s+", " ").trim();
        return flat.length() <= 300 ? flat : flat.substring(0, 300) + "…";
    }
}
