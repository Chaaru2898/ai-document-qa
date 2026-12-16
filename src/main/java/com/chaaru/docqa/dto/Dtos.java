package com.chaaru.docqa.dto;

import com.chaaru.docqa.model.DocumentEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class Dtos {
    private Dtos() {
    }

    public record DocumentResponse(Long id, String filename, String contentType,
                                   long sizeBytes, int chunkCount,
                                   String embeddingModel, Instant createdAt) {
        public static DocumentResponse from(DocumentEntity d) {
            return new DocumentResponse(d.getId(), d.getFilename(), d.getContentType(),
                    d.getSizeBytes(), d.getChunkCount(), d.getEmbeddingModel(), d.getCreatedAt());
        }
    }

    public record AskRequest(
            @NotBlank(message = "question must not be blank")
            @Size(max = 1000, message = "question must be at most 1000 characters")
            String question) {
    }

    public record Citation(int chunkIndex, double score, String excerpt) {
    }

    /**
     * @param answerMode "extractive" (offline, best-matching sentences) or
     *                   "llm" (synthesized by the configured chat model from retrieved context)
     */
    public record AskResponse(Long documentId, String question, String answer,
                              String answerMode, List<Citation> citations) {
    }

    public record ErrorResponse(String error, String message) {
    }
}
