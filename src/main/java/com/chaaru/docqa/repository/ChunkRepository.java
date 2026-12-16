package com.chaaru.docqa.repository;

import com.chaaru.docqa.model.ChunkEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChunkRepository extends JpaRepository<ChunkEntity, Long> {
    List<ChunkEntity> findByDocumentIdOrderByChunkIndexAsc(Long documentId);
}
