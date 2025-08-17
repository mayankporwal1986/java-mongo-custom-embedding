package org.porwalsoft.embeddingservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.porwalsoft.embeddingservice.config.EmbeddingConfig;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class CustomEmbeddingServiceTest {

    private CustomEmbeddingService embeddingService;
    private EmbeddingConfig config;

    @BeforeEach
    void setUp() {
        config = new EmbeddingConfig();
        config.setDimension(1536);
        config.setNormalizeVectors(true);
        config.setUseIdf(true);

        embeddingService = new CustomEmbeddingService(config);
    }

    @Test
    void testGenerateEmbedding() {
        String text = "This is a test document for embedding generation.";

        List<Double> embedding = embeddingService.generateEmbedding(text);

        assertNotNull(embedding);
        assertEquals(1536, embedding.size());

        // Check if normalized
        double norm = Math.sqrt(embedding.stream()
                .mapToDouble(x -> x * x)
                .sum());
        assertEquals(1.0, norm, 0.01);
    }

    @Test
    void testEmbeddingConsistency() {
        String text = "Consistent text for testing";

        List<Double> embedding1 = embeddingService.generateEmbedding(text);
        List<Double> embedding2 = embeddingService.generateEmbedding(text);

        // Embeddings should be identical for same input
        assertEquals(embedding1, embedding2);
    }

    @Test
    void testSimilarityCalculation() {
        String text1 = "Machine learning is a subset of artificial intelligence";
        String text2 = "AI includes machine learning as a major component";
        String text3 = "The weather is nice today";

        List<Double> emb1 = embeddingService.generateEmbedding(text1);
        List<Double> emb2 = embeddingService.generateEmbedding(text2);
        List<Double> emb3 = embeddingService.generateEmbedding(text3);

        double similarity12 = embeddingService.calculateSimilarity(emb1, emb2);
        double similarity13 = embeddingService.calculateSimilarity(emb1, emb3);

        // Similar texts should have higher similarity
        assertTrue(similarity12 > similarity13);
    }

    @Test
    void testEmptyText() {
        List<Double> embedding = embeddingService.generateEmbedding("");

        assertNotNull(embedding);
        assertEquals(1536, embedding.size());
    }
}
