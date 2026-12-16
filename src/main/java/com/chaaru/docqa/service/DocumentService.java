package com.chaaru.docqa.service;

import com.chaaru.docqa.dto.Dtos;
import com.chaaru.docqa.model.ChunkEntity;
import com.chaaru.docqa.model.DocumentEntity;
import com.chaaru.docqa.repository.ChunkRepository;
import com.chaaru.docqa.repository.DocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * The RAG pipeline:
 * upload → extract text → chunk → embed each chunk → store;
 * ask → embed question → cosine-rank chunks → answer from top chunks with citations.
 */
@Service
public class DocumentService {

    static final int TOP_K = 4;

    private final DocumentRepository documents;
    private final ChunkRepository chunks;
    private final TextExtractor extractor;
    private final ChunkingService chunking;
    private final EmbeddingService embeddings;
    private final RetrievalService retrieval;
    private final AnswerService answers;

    public DocumentService(DocumentRepository documents, ChunkRepository chunks,
                           TextExtractor extractor, ChunkingService chunking,
                           EmbeddingService embeddings, RetrievalService retrieval,
                           AnswerService answers) {
        this.documents = documents;
        this.chunks = chunks;
        this.extractor = extractor;
        this.chunking = chunking;
        this.embeddings = embeddings;
        this.retrieval = retrieval;
        this.answers = answers;
    }

    @Transactional
    public Dtos.DocumentResponse upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please choose a non-empty .pdf, .txt, or .md file.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read the uploaded file: " + e.getMessage());
        }
        String text = extractor.extract(file.getOriginalFilename(), bytes);
        List<String> pieces = chunking.chunk(text);
        if (pieces.isEmpty()) {
            throw new IllegalArgumentException(
                    "No readable text found in '" + file.getOriginalFilename() + "'.");
        }
        DocumentEntity document = new DocumentEntity(
                file.getOriginalFilename(), file.getContentType(), file.getSize(), embeddings.modelName());
        for (int i = 0; i < pieces.size(); i++) {
            float[] vector = embeddings.embed(pieces.get(i));
            document.addChunk(new ChunkEntity(i, pieces.get(i), retrieval.toJson(vector)));
        }
        return Dtos.DocumentResponse.from(documents.save(document));
    }

    @Transactional(readOnly = true)
    public List<Dtos.DocumentResponse> list() {
        return documents.findAllByOrderByCreatedAtDesc().stream()
                .map(Dtos.DocumentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Dtos.DocumentResponse get(Long id) {
        return Dtos.DocumentResponse.from(find(id));
    }

    @Transactional
    public void delete(Long id) {
        documents.delete(find(id));
    }

    @Transactional(readOnly = true)
    public Dtos.AskResponse ask(Long documentId, String question) {
        DocumentEntity document = find(documentId);
        List<ChunkEntity> docChunks = chunks.findByDocumentIdOrderByChunkIndexAsc(documentId);
        float[] questionVector = embeddings.embed(question);
        List<RetrievalService.ScoredChunk> top = retrieval.topK(docChunks, questionVector, TOP_K);
        AnswerService.Answer answer = answers.answer(question, top);
        return new Dtos.AskResponse(document.getId(), question, answer.text(),
                answer.mode(), answers.citations(top));
    }

    private DocumentEntity find(Long id) {
        return documents.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Document " + id + " not found"));
    }
}
