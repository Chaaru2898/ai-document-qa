package com.chaaru.docqa.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "chunks")
public class ChunkEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private DocumentEntity document;

    @Column(nullable = false)
    private int chunkIndex;

    @Column(nullable = false, length = 4000)
    private String text;

    /** Embedding vector stored as a JSON array of floats, e.g. [0.12,-0.03,...]. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String embeddingJson;

    public ChunkEntity() {
    }

    public ChunkEntity(int chunkIndex, String text, String embeddingJson) {
        this.chunkIndex = chunkIndex;
        this.text = text;
        this.embeddingJson = embeddingJson;
    }

    public Long getId() { return id; }
    public DocumentEntity getDocument() { return document; }
    public void setDocument(DocumentEntity document) { this.document = document; }
    public int getChunkIndex() { return chunkIndex; }
    public String getText() { return text; }
    public String getEmbeddingJson() { return embeddingJson; }
}
