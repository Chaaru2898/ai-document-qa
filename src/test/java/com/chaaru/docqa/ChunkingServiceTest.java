package com.chaaru.docqa;

import com.chaaru.docqa.service.ChunkingService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkingServiceTest {

    private final ChunkingService chunking = new ChunkingService();

    @Test
    void blankTextProducesNoChunks() {
        assertTrue(chunking.chunk("").isEmpty());
        assertTrue(chunking.chunk("   \n  ").isEmpty());
        assertTrue(chunking.chunk(null).isEmpty());
    }

    @Test
    void shortTextIsOneChunk() {
        List<String> chunks = chunking.chunk("Refunds are issued within 30 days of purchase.");
        assertEquals(1, chunks.size());
        assertTrue(chunks.get(0).contains("Refunds"));
    }

    @Test
    void longTextSplitsIntoOverlappingChunksWithinSizeLimit() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 60; i++) {
            text.append("Sentence number ").append(i)
                    .append(" explains an important policy detail in some depth. ");
        }
        List<String> chunks = chunking.chunk(text.toString());
        assertTrue(chunks.size() > 3, "expected several chunks, got " + chunks.size());
        for (String chunk : chunks) {
            assertTrue(chunk.length() <= ChunkingService.CHUNK_SIZE,
                    "chunk too long: " + chunk.length());
        }
        // Overlap: the start of chunk 2 should repeat text from the end of chunk 1.
        String first = chunks.get(0);
        String secondStart = chunks.get(1).substring(0, Math.min(40, chunks.get(1).length()));
        assertTrue(first.contains(secondStart.trim().split(" ")[0]),
                "expected overlap between consecutive chunks");
    }
}
