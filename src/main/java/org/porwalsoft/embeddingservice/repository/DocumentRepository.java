package org.porwalsoft.embeddingservice.repository;

import org.porwalsoft.embeddingservice.model.DocumentEntity;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface DocumentRepository extends MongoRepository<DocumentEntity, String> {

    List<DocumentEntity> findBySource(String source);

    List<DocumentEntity> findByTitleContainingIgnoreCase(String title);

    List<DocumentEntity> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    List<DocumentEntity> findTop10ByOrderByCreatedAtDesc();

    @Query("{'metadata.?0': ?1}")
    List<DocumentEntity> findByMetadataField(String field, Object value);

    long countBySource(String source);
}