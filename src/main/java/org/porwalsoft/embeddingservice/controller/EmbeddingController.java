package org.porwalsoft.embeddingservice.controller;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.porwalsoft.embeddingservice.model.DocumentEntity;
import org.porwalsoft.embeddingservice.model.EmbeddingRequest;
import org.porwalsoft.embeddingservice.model.EmbeddingResponse;
import org.porwalsoft.embeddingservice.service.DocumentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@RestController
@RequestMapping("/api/embeddings")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class EmbeddingController {

    private final DocumentService documentService;

    /**
     * Generate embedding for text and optionally store document
     */
    @PostMapping("/generate")
    public ResponseEntity<EmbeddingResponse> generateEmbedding(@Valid @RequestBody EmbeddingRequest request) {
        log.info("Received embedding request for content: {}",
                request.getContent().length() > 50 ?
                        request.getContent().substring(0, 50) + "..." :
                        request.getContent());

        EmbeddingResponse response = documentService.processEmbeddingRequest(request);

        if ("success".equals(response.getStatus())) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Find similar documents using semantic search
     */
    @PostMapping("/search")
    public ResponseEntity<List<DocumentEntity>> searchSimilarDocuments(
            @RequestParam String query,
            @RequestParam(defaultValue = "5") int limit) {

        log.info("Searching for DocumentEntitys similar to: {}", query);

        List<DocumentEntity> similarDocs = documentService.findSimilarDocuments(query, limit);
        return ResponseEntity.ok(similarDocs);
    }

    /**
     * Get document by ID
     */
    @GetMapping("/documents/{id}")
    public ResponseEntity<DocumentEntity> getDocument(@PathVariable String id) {
        log.info("Retrieving document with ID: {}", id);

        Optional<DocumentEntity> document = documentService.getDocumentById(id);
        return document.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get all documents
     */
    @GetMapping("/documents")
    public ResponseEntity<List<DocumentEntity>> getAllDocuments() {
        log.info("Retrieving all documents");

        List<DocumentEntity> documents = documentService.getAllDocuments();
        return ResponseEntity.ok(documents);
    }

    /**
     * Delete document
     */
    @DeleteMapping("/documents/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable String id) {
        log.info("Deleting document with ID: {}", id);

        boolean deleted = documentService.deleteDocument(id);
        return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    /**
     * Update document embedding
     */
    @PutMapping("/documents/{id}/embedding")
    public ResponseEntity<DocumentEntity> updateDocumentEmbedding(@PathVariable String id) {
        log.info("Updating embedding for document ID: {}", id);

        Optional<DocumentEntity> updatedDoc = documentService.updateDocumentEmbedding(id);
        return updatedDoc.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get system statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getSystemStats() {
        log.info("Retrieving system statistics");

        Map<String, Object> stats = documentService.getSystemStats();
        return ResponseEntity.ok(stats);
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = Map.of(
                "status", "UP",
                "service", "embedding-service",
                "timestamp", System.currentTimeMillis()
        );
        return ResponseEntity.ok(health);
    }
}