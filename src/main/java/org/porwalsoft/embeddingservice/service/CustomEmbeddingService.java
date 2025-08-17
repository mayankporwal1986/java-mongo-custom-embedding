package org.porwalsoft.embeddingservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.porwalsoft.embeddingservice.config.EmbeddingConfig;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomEmbeddingService {

    private final EmbeddingConfig config;

    // Vocabulary and frequency maps
    private final Map<String, Integer> vocabulary = new ConcurrentHashMap<>();
    private final Map<String, Double> idfScores = new ConcurrentHashMap<>();
    private final Map<String, Integer> wordFrequency = new ConcurrentHashMap<>();

    // Patterns for text processing
    private static final Pattern WORD_PATTERN = Pattern.compile("\\b\\w+\\b");
    private static final Pattern PUNCTUATION_PATTERN = Pattern.compile("[^a-zA-Z0-9\\s]");

    // Semantic feature extractors
    private final Map<String, Double> semanticFeatures = new ConcurrentHashMap<>();

    /**
     * Generate custom embedding vector for given text
     */
    public List<Double> generateEmbedding(String text) {
        log.debug("Generating embedding for text of length: {}", text.length());

        long startTime = System.currentTimeMillis();

        // Step 1: Preprocess text
        String processedText = preprocessText(text);

        // Step 2: Extract features
        Map<String, Double> features = extractFeatures(processedText);

        // Step 3: Generate embedding vector
        List<Double> embedding = createEmbeddingVector(features, text);

        // Step 4: Normalize if required
        if (config.getNormalizeVectors()) {
            embedding = normalizeVector(embedding);
        }

        long endTime = System.currentTimeMillis();
        log.debug("Embedding generation completed in {} ms", endTime - startTime);

        return embedding;
    }

    /**
     * Preprocess text for embedding generation
     */
    private String preprocessText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "";
        }

        return text.toLowerCase()
                .trim()
                .replaceAll("\\s+", " ")
                .replaceAll(PUNCTUATION_PATTERN.pattern(), " ");
    }

    /**
     * Extract various features from text
     */
    private Map<String, Double> extractFeatures(String text) {
        Map<String, Double> features = new HashMap<>();

        // 1. Word frequency features
        features.putAll(extractWordFrequencyFeatures(text));

        // 2. N-gram features
        features.putAll(extractNgramFeatures(text));

        // 3. Statistical features
        features.putAll(extractStatisticalFeatures(text));

        // 4. Semantic features
        features.putAll(extractSemanticFeatures(text));

        return features;
    }

    /**
     * Extract word frequency features with TF-IDF
     */
    private Map<String, Double> extractWordFrequencyFeatures(String text) {
        Map<String, Double> features = new HashMap<>();
        Map<String, Integer> wordCounts = new HashMap<>();

        // Count words
        String[] words = text.split("\\s+");
        for (String word : words) {
            if (!word.trim().isEmpty()) {
                wordCounts.put(word, wordCounts.getOrDefault(word, 0) + 1);
                wordFrequency.put(word, wordFrequency.getOrDefault(word, 0) + 1);
            }
        }

        // Calculate TF-IDF scores
        int totalWords = words.length;
        for (Map.Entry<String, Integer> entry : wordCounts.entrySet()) {
            String word = entry.getKey();
            int count = entry.getValue();

            // Term Frequency
            double tf = (double) count / totalWords;

            // Inverse Document Frequency (simplified)
            double idf = config.getUseIdf() ?
                    Math.log(1.0 + 1.0 / (1.0 + wordFrequency.getOrDefault(word, 1))) : 1.0;

            features.put("word_" + word, tf * idf);
        }

        return features;
    }

    /**
     * Extract n-gram features
     */
    private Map<String, Double> extractNgramFeatures(String text) {
        Map<String, Double> features = new HashMap<>();
        String[] words = text.split("\\s+");

        // Character n-grams
        for (int n = 2; n <= Math.min(config.getNgramSize(), text.length()); n++) {
            Map<String, Integer> ngramCounts = new HashMap<>();

            for (int i = 0; i <= text.length() - n; i++) {
                String ngram = text.substring(i, i + n);
                ngramCounts.put(ngram, ngramCounts.getOrDefault(ngram, 0) + 1);
            }

            // Add n-gram features
            for (Map.Entry<String, Integer> entry : ngramCounts.entrySet()) {
                features.put("ngram_" + n + "_" + entry.getKey(),
                        (double) entry.getValue() / (text.length() - n + 1));
            }
        }

        // Word n-grams
        if (words.length > 1) {
            for (int n = 2; n <= Math.min(3, words.length); n++) {
                for (int i = 0; i <= words.length - n; i++) {
                    String wordNgram = String.join("_", Arrays.copyOfRange(words, i, i + n));
                    features.put("word_ngram_" + wordNgram, 1.0 / (words.length - n + 1));
                }
            }
        }

        return features;
    }

    /**
     * Extract statistical features
     */
    private Map<String, Double> extractStatisticalFeatures(String text) {
        Map<String, Double> features = new HashMap<>();
        String[] words = text.split("\\s+");

        // Basic statistics
        features.put("text_length", (double) text.length());
        features.put("word_count", (double) words.length);
        features.put("avg_word_length", words.length > 0 ?
                text.chars().filter(Character::isLetter).count() / (double) words.length : 0.0);

        // Character distributions
        Map<Character, Integer> charCounts = new HashMap<>();
        for (char c : text.toCharArray()) {
            if (Character.isLetter(c)) {
                charCounts.put(c, charCounts.getOrDefault(c, 0) + 1);
            }
        }

        // Add character frequency features
        int totalChars = text.length();
        for (Map.Entry<Character, Integer> entry : charCounts.entrySet()) {
            features.put("char_freq_" + entry.getKey(),
                    (double) entry.getValue() / totalChars);
        }

        return features;
    }

    /**
     * Extract semantic features
     */
    private Map<String, Double> extractSemanticFeatures(String text) {
        Map<String, Double> features = new HashMap<>();

        // Sentiment indicators (simple approach)
        String[] positiveWords = {"good", "great", "excellent", "positive", "amazing", "wonderful"};
        String[] negativeWords = {"bad", "terrible", "awful", "negative", "horrible", "poor"};

        int positiveCount = 0;
        int negativeCount = 0;

        String lowerText = text.toLowerCase();
        for (String word : positiveWords) {
            if (lowerText.contains(word)) positiveCount++;
        }
        for (String word : negativeWords) {
            if (lowerText.contains(word)) negativeCount++;
        }

        features.put("sentiment_positive", (double) positiveCount);
        features.put("sentiment_negative", (double) negativeCount);
        features.put("sentiment_neutral", text.split("\\s+").length - positiveCount - negativeCount > 0 ? 1.0 : 0.0);

        // Topic indicators (simple keyword-based)
        Map<String, String[]> topicKeywords = Map.of(
                "technology", new String[]{"computer", "software", "data", "algorithm", "digital"},
                "business", new String[]{"company", "market", "profit", "revenue", "customer"},
                "science", new String[]{"research", "study", "analysis", "experiment", "hypothesis"},
                "health", new String[]{"medical", "health", "disease", "treatment", "patient"}
        );

        for (Map.Entry<String, String[]> topic : topicKeywords.entrySet()) {
            int keywordCount = 0;
            for (String keyword : topic.getValue()) {
                if (lowerText.contains(keyword)) keywordCount++;
            }
            features.put("topic_" + topic.getKey(), (double) keywordCount);
        }

        return features;
    }

    /**
     * Create final embedding vector from extracted features
     */
    private List<Double> createEmbeddingVector(Map<String, Double> features, String originalText) {
        List<Double> embedding = new ArrayList<>();

        // Convert features to fixed-size vector
        List<String> sortedFeatures = features.keySet().stream()
                .sorted()
                .collect(Collectors.toList());

        // Hash-based feature mapping to ensure consistent dimensionality
        for (int i = 0; i < config.getDimension(); i++) {
            double value = 0.0;

            // Use multiple hash functions for better distribution
            int hash1 = Math.abs((originalText + "_" + i).hashCode()) % sortedFeatures.size();
            int hash2 = Math.abs((originalText + "_hash2_" + i).hashCode()) % sortedFeatures.size();
            int hash3 = Math.abs((originalText + "_hash3_" + i).hashCode()) % sortedFeatures.size();

            if (!sortedFeatures.isEmpty()) {
                String feature1 = sortedFeatures.get(hash1);
                String feature2 = sortedFeatures.get(hash2);
                String feature3 = sortedFeatures.get(hash3);

                // Combine multiple feature values
                value = features.getOrDefault(feature1, 0.0) * 0.5 +
                        features.getOrDefault(feature2, 0.0) * 0.3 +
                        features.getOrDefault(feature3, 0.0) * 0.2;

                // Add some randomness based on position
                double positionWeight = Math.sin(i * 0.1) * 0.1;
                value += positionWeight;
            }

            // Add text-based component
            if (i < originalText.length()) {
                value += (double) originalText.charAt(i % originalText.length()) / 1000.0;
            }

            embedding.add(value);
        }

        return embedding;
    }

    /**
     * Normalize vector to unit length
     */
    private List<Double> normalizeVector(List<Double> vector) {
        double norm = Math.sqrt(vector.stream()
                .mapToDouble(x -> x * x)
                .sum());

        if (norm == 0.0) {
            return vector.stream()
                    .map(x -> 0.0)
                    .collect(Collectors.toList());
        }

        return vector.stream()
                .map(x -> x / norm)
                .collect(Collectors.toList());
    }

    /**
     * Calculate cosine similarity between two embeddings
     */
    public double calculateSimilarity(List<Double> embedding1, List<Double> embedding2) {
        if (embedding1.size() != embedding2.size()) {
            throw new IllegalArgumentException("Embeddings must have the same dimension");
        }

        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        for (int i = 0; i < embedding1.size(); i++) {
            dotProduct += embedding1.get(i) * embedding2.get(i);
            norm1 += embedding1.get(i) * embedding1.get(i);
            norm2 += embedding2.get(i) * embedding2.get(i);
        }

        if (norm1 == 0.0 || norm2 == 0.0) {
            return 0.0;
        }

        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    /**
     * Get embedding dimension
     */
    public int getDimension() {
        return config.getDimension();
    }
}