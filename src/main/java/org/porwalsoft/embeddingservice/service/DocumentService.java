package org.porwalsoft.embeddingservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.porwalsoft.embeddingservice.model.DocumentEntity;
import org.porwalsoft.embeddingservice.model.EmbeddingRequest;
import org.porwalsoft.embeddingservice.model.EmbeddingResponse;
import org.porwalsoft.embeddingservice.repository.DocumentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final CustomEmbeddingService embeddingService;

    /**
     * Process embedding request and store document
     */
    public EmbeddingResponse processEmbeddingRequest(EmbeddingRequest request) {
        log.info("Processing embedding request for content length: {}", request.getContent().length());

        long startTime = System.currentTimeMillis();

        try {
            // Generate embedding
            List<Double> embedding = embeddingService.generateEmbedding(request.getContent());

            String documentId = null;

            // Store document if requested
            if (request.getStoreDocument()) {
                DocumentEntity document = DocumentEntity.builder()
                        .title(request.getTitle())
                        .content(request.getContent())
                        .source(request.getSource())
                        .embedding(embedding)
                        .metadata(request.getMetadata())
                        .embeddingDimension(embeddingService.getDimension())
                        .embeddingModel("custom-embedding-v1")
                        .createdAt(LocalDateTime.now())
                        .updatedAt(LocalDateTime.now())
                        .build();

                DocumentEntity savedDocument = documentRepository.save(document);
                documentId = savedDocument.getId();

                log.info("Document saved with ID: {}", documentId);
            }

            long endTime = System.currentTimeMillis();
            double processingTime = endTime - startTime;

            return EmbeddingResponse.builder()
                    .documentId(documentId)
                    .embedding(embedding)
                    .dimension(embedding.size())
                    .model("custom-embedding-v1")
                    .processingTimeMs(processingTime)
                    .status("success")
                    .message("Embedding generated successfully")
                    .timestamp(LocalDateTime.now())
                    .build();

        } catch (Exception e) {
            log.error("Error processing embedding request", e);

            long endTime = System.currentTimeMillis();
            double processingTime = endTime - startTime;

            return EmbeddingResponse.builder()
                    .processingTimeMs(processingTime)
                    .status("error")
                    .message("Failed to generate embedding: " + e.getMessage())
                    .timestamp(LocalDateTime.now())
                    .build();
        }
    }

    /**
     * Find similar documents
     */
    public List<DocumentEntity> findSimilarDocuments(String text, int limit) {
        log.info("Finding similar documents for text length: {}", text.length());

        // Generate embedding for query text
        List<Double> queryEmbedding = embeddingService.generateEmbedding(text);

        // Get all documents (in production, you'd use vector search)
        List<DocumentEntity> allDocuments = documentRepository.findAll();

        // Calculate similarities and sort
        return allDocuments.stream()
                .filter(doc -> doc.getEmbedding() != null && !doc.getEmbedding().isEmpty())
                .map(doc -> {
                    double similarity = embeddingService.calculateSimilarity(queryEmbedding, doc.getEmbedding());
                    // Add similarity to metadata for sorting
                    doc.getMetadata().put("similarity", similarity);
                    return doc;
                })
                .sorted((d1, d2) -> {
                    double sim1 = (Double) d1.getMetadata().getOrDefault("similarity", 0.0);
                    double sim2 = (Double) d2.getMetadata().getOrDefault("similarity", 0.0);
                    return Double.compare(sim2, sim1); // Descending order
                })
                .limit(limit)
                .toList();
    }

    /**
     * Get document by ID
     */
    public Optional<DocumentEntity> getDocumentById(String id) {
        return documentRepository.findById(id);
    }

    /**
     * Get all documents
     */
    public List<DocumentEntity> getAllDocuments() {
        return documentRepository.findAll();
    }

    /**
     * Delete document by ID
     */
    public boolean deleteDocument(String id) {
        try {
            documentRepository.deleteById(id);
            log.info("Document deleted with ID: {}", id);
            return true;
        } catch (Exception e) {
            log.error("Error deleting document with ID: {}", id, e);
            return false;
        }
    }

    /**
     * Update document embedding
     */
    public Optional<DocumentEntity> updateDocumentEmbedding(String id) {
        Optional<DocumentEntity> docOpt = documentRepository.findById(id);

        if (docOpt.isPresent()) {
            DocumentEntity document = docOpt.get();

            // Regenerate embedding
            List<Double> newEmbedding = embeddingService.generateEmbedding(document.getContent());
            document.setEmbedding(newEmbedding);
            document.updateTimestamp();

            DocumentEntity updatedDoc = documentRepository.save(document);
            log.info("Updated embedding for document ID: {}", id);

            return Optional.of(updatedDoc);
        }

        return Optional.empty();
    }

    /**
     * Get system statistics
     */
    public Map<String, Object> getSystemStats() {
        long totalDocuments = documentRepository.count();
        List<DocumentEntity> recentDocs = documentRepository.findTop10ByOrderByCreatedAtDesc();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalDocuments", totalDocuments);
        stats.put("embeddingDimension", embeddingService.getDimension());
        stats.put("recentDocumentsCount", recentDocs.size());
        stats.put("lastUpdate", recentDocs.isEmpty() ? null : recentDocs.get(0).getCreatedAt());

        return stats;
    }
}