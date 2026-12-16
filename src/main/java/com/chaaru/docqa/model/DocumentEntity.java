package com.chaaru.docqa.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "documents")
public class DocumentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String filename;

    private String contentType;
    private long sizeBytes;
    private int chunkCount;

    /** Which embedding model produced this document's chunk vectors. */
    private String embeddingModel;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "document", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ChunkEntity> chunks = new ArrayList<>();

    public DocumentEntity() {
    }

    public DocumentEntity(String filename, String contentType, long sizeBytes, String embeddingModel) {
        this.filename = filename;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.embeddingModel = embeddingModel;
    }

    public void addChunk(ChunkEntity chunk) {
        chunk.setDocument(this);
        chunks.add(chunk);
        chunkCount = chunks.size();
    }

    public Long getId() { return id; }
    public String getFilename() { return filename; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public int getChunkCount() { return chunkCount; }
    public String getEmbeddingModel() { return embeddingModel; }
    public Instant getCreatedAt() { return createdAt; }
    public List<ChunkEntity> getChunks() { return chunks; }
}
