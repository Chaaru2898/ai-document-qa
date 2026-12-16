package com.chaaru.docqa.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits document text into overlapping chunks for retrieval.
 *
 * <p>Chunks are ~800 characters with ~150 characters of overlap, so a fact that
 * straddles a boundary still appears whole in at least one chunk. Splits prefer
 * paragraph, then sentence, then word boundaries over cutting mid-word.
 */
@Service
public class ChunkingService {

    public static final int CHUNK_SIZE = 800;
    public static final int OVERLAP = 150;

    public List<String> chunk(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String normalized = text.replace("\r\n", "\n").replaceAll("[ \t]+", " ").trim();
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(start + CHUNK_SIZE, normalized.length());
            if (end < normalized.length()) {
                end = findBoundary(normalized, start, end);
            }
            String piece = normalized.substring(start, end).trim();
            if (!piece.isEmpty()) {
                chunks.add(piece);
            }
            if (end >= normalized.length()) {
                break;
            }
            // Step back by the overlap, then forward to a word boundary.
            int next = Math.max(start + 1, end - OVERLAP);
            while (next < end && !Character.isWhitespace(normalized.charAt(next))) {
                next++;
            }
            start = next;
        }
        return chunks;
    }

    /** Find a clean split point at or before {@code end}, not too close to {@code start}. */
    private int findBoundary(String text, int start, int end) {
        int minEnd = start + CHUNK_SIZE / 2;
        int paragraph = text.lastIndexOf("\n\n", end);
        if (paragraph >= minEnd) {
            return paragraph;
        }
        for (int i = end - 1; i >= minEnd; i--) {
            char c = text.charAt(i);
            if (c == '.' || c == '!' || c == '?') {
                return i + 1;
            }
        }
        int space = text.lastIndexOf(' ', end);
        return space >= minEnd ? space : end;
    }
}
