package org.porwalsoft.embeddingservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.porwalsoft.embeddingservice.model.DocumentEntity;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class VectorSearchService {

    private final MongoTemplate mongoTemplate;

    /**
     * Perform vector search using MongoDB Atlas Vector Search
     */
    public List<DocumentEntity> vectorSearch(List<Double> queryVector, int limit) {
        try {
            // Create custom vector search stage using AggregationOperation
            AggregationOperation vectorSearchStage = context -> new Document("$vectorSearch",
                    new Document()
                            .append("index", "vector_index")
                            .append("path", "embedding")
                            .append("queryVector", queryVector)
                            .append("numCandidates", limit * 10)
                            .append("limit", limit)
            );

            // Create add fields stage for score
            AggregationOperation addScoreStage = context -> new Document("$addFields",
                    new Document("score", new Document("$meta", "vectorSearchScore"))
            );

            // MongoDB Atlas Vector Search aggregation pipeline
            Aggregation aggregation = Aggregation.newAggregation(
                    vectorSearchStage,
                    addScoreStage,
                    // Project required fields
                    Aggregation.project("id", "title", "content", "source", "embedding", "metadata", "createdAt", "score")
            );

            AggregationResults<DocumentEntity> results = mongoTemplate.aggregate(
                    aggregation, "documents", DocumentEntity.class);

            List<DocumentEntity> documents = results.getMappedResults();
            log.info("Vector search returned {} documents", documents.size());

            return documents;

        } catch (Exception e) {
            log.error("Vector search failed, falling back to similarity calculation", e);
            // Fallback to manual similarity calculation
            return performManualSimilaritySearch(queryVector, limit);
        }
    }

    /**
     * Alternative vector search method using raw MongoDB aggregation
     */
    public List<DocumentEntity> vectorSearchAlternative(List<Double> queryVector, int limit) {
        try {
            return mongoTemplate.execute(DocumentEntity.class, collection -> {
                List<Document> pipeline = List.of(
                        new Document("$vectorSearch",
                                new Document()
                                        .append("index", "vector_index")
                                        .append("path", "embedding")
                                        .append("queryVector", queryVector)
                                        .append("numCandidates", limit * 10)
                                        .append("limit", limit)
                        ),
                        new Document("$addFields",
                                new Document("score", new Document("$meta", "vectorSearchScore"))
                        ),
                        new Document("$project",
                                new Document()
                                        .append("id", 1)
                                        .append("title", 1)
                                        .append("content", 1)
                                        .append("source", 1)
                                        .append("embedding", 1)
                                        .append("metadata", 1)
                                        .append("createdAt", 1)
                                        .append("score", 1)
                        )
                );

                return collection.aggregate(pipeline, DocumentEntity.class).into(new ArrayList<>());
            });

        } catch (Exception e) {
            log.error("Alternative vector search failed, falling back to similarity calculation", e);
            return performManualSimilaritySearch(queryVector, limit);
        }
    }

    /**
     * Fallback method for similarity search when Atlas Vector Search is not available
     */
    private List<DocumentEntity> performManualSimilaritySearch(List<Double> queryVector, int limit) {
        try {
            // Get all documents
            List<DocumentEntity> allDocuments = mongoTemplate.findAll(DocumentEntity.class);

            // Calculate similarities
            return allDocuments.stream()
                    .filter(doc -> doc.getEmbedding() != null && !doc.getEmbedding().isEmpty())
                    .map(doc -> {
                        double similarity = calculateCosineSimilarity(queryVector, doc.getEmbedding());
                        if (doc.getMetadata() == null) {
                            doc.setMetadata(new java.util.HashMap<>());
                        }
                        doc.getMetadata().put("similarity", similarity);
                        return doc;
                    })
                    .sorted((d1, d2) -> {
                        double sim1 = (Double) d1.getMetadata().getOrDefault("similarity", 0.0);
                        double sim2 = (Double) d2.getMetadata().getOrDefault("similarity", 0.0);
                        return Double.compare(sim2, sim1);
                    })
                    .limit(limit)
                    .toList();
        } catch (Exception e) {
            log.error("Manual similarity search failed", e);
            return new ArrayList<>();
        }
    }

    /**
     * Calculate cosine similarity between two vectors
     */
    private double calculateCosineSimilarity(List<Double> vector1, List<Double> vector2) {
        if (vector1.size() != vector2.size()) {
            log.warn("Vector dimensions do not match: {} vs {}", vector1.size(), vector2.size());
            return 0.0;
        }

        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        for (int i = 0; i < vector1.size(); i++) {
            double val1 = vector1.get(i);
            double val2 = vector2.get(i);

            dotProduct += val1 * val2;
            norm1 += val1 * val1;
            norm2 += val2 * val2;
        }

        if (norm1 == 0.0 || norm2 == 0.0) {
            log.warn("One of the vectors has zero magnitude");
            return 0.0;
        }

        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    /**
     * Search for similar documents by text content (fallback when no embeddings exist)
     */
    public List<DocumentEntity> textSearch(String searchTerm, int limit) {
        try {
            // Create custom addFields stage for text search score
            AggregationOperation addTextScoreStage = context -> new Document("$addFields",
                    new Document("score", new Document("$meta", "textScore"))
            );

            // Use MongoDB text search if text index exists
            Aggregation aggregation = Aggregation.newAggregation(
                    Aggregation.match(org.springframework.data.mongodb.core.query.Criteria
                            .where("$text").is(org.springframework.data.mongodb.core.query.TextCriteria.forDefaultLanguage().matching(searchTerm))),
                    addTextScoreStage,
                    Aggregation.sort(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "score")),
                    Aggregation.limit(limit)
            );

            AggregationResults<DocumentEntity> results = mongoTemplate.aggregate(
                    aggregation, "documents", DocumentEntity.class);

            List<DocumentEntity> documents = results.getMappedResults();
            log.info("Text search for '{}' returned {} documents", searchTerm, documents.size());

            return documents;
        } catch (Exception e) {
            log.error("Text search failed for term: {}", searchTerm, e);
            return new ArrayList<>();
        }
    }

    /**
     * Alternative text search method using custom aggregation operation
     */
    public List<DocumentEntity> textSearchAlternative(String searchTerm, int limit) {
        try {
            // Create custom addFields stage for text search score
            AggregationOperation addTextScoreStage = context -> new Document("$addFields",
                    new Document("score", new Document("$meta", "textScore"))
            );

            Aggregation aggregation = Aggregation.newAggregation(
                    Aggregation.match(org.springframework.data.mongodb.core.query.Criteria
                            .where("$text").is(org.springframework.data.mongodb.core.query.TextCriteria.forDefaultLanguage().matching(searchTerm))),
                    addTextScoreStage,
                    Aggregation.sort(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "score")),
                    Aggregation.limit(limit)
            );

            AggregationResults<DocumentEntity> results = mongoTemplate.aggregate(
                    aggregation, "documents", DocumentEntity.class);

            List<DocumentEntity> documents = results.getMappedResults();
            log.info("Alternative text search for '{}' returned {} documents", searchTerm, documents.size());

            return documents;
        } catch (Exception e) {
            log.error("Alternative text search failed for term: {}", searchTerm, e);
            return new ArrayList<>();
        }
    }

    /**
     * Simple text search using raw MongoDB aggregation
     */
    public List<DocumentEntity> textSearchRaw(String searchTerm, int limit) {
        try {
            return mongoTemplate.execute(DocumentEntity.class, collection -> {
                List<Document> pipeline = List.of(
                        new Document("$match",
                                new Document("$text", new Document("$search", searchTerm))
                        ),
                        new Document("$addFields",
                                new Document("score", new Document("$meta", "textScore"))
                        ),
                        new Document("$sort",
                                new Document("score", new Document("$meta", "textScore"))
                        ),
                        new Document("$limit", limit)
                );

                return collection.aggregate(pipeline, DocumentEntity.class).into(new ArrayList<>());
            });
        } catch (Exception e) {
            log.error("Raw text search failed for term: {}", searchTerm, e);
            return new ArrayList<>();
        }
    }
}