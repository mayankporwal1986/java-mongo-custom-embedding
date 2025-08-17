# README.md
# Java Spring Boot Custom Embedding Service

A complete Spring Boot application that generates custom 1536-dimensional embeddings using proprietary logic and stores them in MongoDB Atlas with vector search capabilities.

## 🚀 Features

- **Custom Embedding Generation**: Proprietary algorithm generating 1536-dimensional vectors
- **Multiple Feature Extraction**:
    - TF-IDF word frequency features
    - Character and word n-grams
    - Statistical text features
    - Basic semantic indicators
    - Topic classification features
- **MongoDB Atlas Integration**: Vector storage with search capabilities
- **RESTful API**: Complete CRUD operations for documents
- **Vector Search**: Similarity search using cosine similarity
- **Validation & Error Handling**: Comprehensive input validation
- **Health Monitoring**: System statistics and health endpoints

## 🛠 Technology Stack

- **Java 17**
- **Spring Boot 3.2.0**
- **Spring Data MongoDB**
- **MongoDB Atlas**
- **Apache Commons** (Text & Math)
- **Lombok**
- **Maven**

## 📦 Installation & Setup

### 1. Prerequisites
- Java 17 or higher
- Maven 3.6+
- MongoDB Atlas account

### 2. Clone and Build
```bash
git clone <repository>
cd embedding-service
mvn clean install
```

### 3. Configuration
Update `application.yml`:
```yaml
spring:
  data:
    mongodb:
      uri: mongodb+srv://username:password@cluster.mongodb.net/embeddingdb?retryWrites=true&w=majority
      database: embeddingdb
```

### 4. MongoDB Atlas Vector Index
Create a vector search index in Atlas:
```javascript
{
  "mappings": {
    "fields": {
      "embedding": {
        "dimensions": 1536,
        "similarity": "cosine",
        "type": "knnVector"
      }
    }
  }
}
```

### 5. Run Application
```bash
mvn spring-boot:run
```

## 🔌 API Endpoints

### Generate Embedding
```bash
POST /api/embeddings/generate
Content-Type: application/json

{
  "content": "Your text content here",
  "title": "Document Title",
  "source": "source_identifier",
  "metadata": {"key": "value"},
  "storeDocument": true
}
```

### Search Similar Documents
```bash
POST /api/embeddings/search?query=search text&limit=5
```

### Get All Documents
```bash
GET /api/embeddings/documents
```

### Get Document by ID
```bash
GET /api/embeddings/documents/{id}
```

### Delete Document
```bash
DELETE /api/embeddings/documents/{id}
```

### System Statistics
```bash
GET /api/embeddings/stats
```

### Health Check
```bash
GET /api/embeddings/health
```

## 🧮 Custom Embedding Algorithm

The proprietary embedding generation process includes:

1. **Text Preprocessing**: Normalization, tokenization, cleaning
2. **Feature Extraction**:
    - **Word Frequency**: TF-IDF weighted term frequencies
    - **N-gram Features**: Character and word n-grams (2-3 grams)
    - **Statistical Features**: Text length, word count, character distribution
    - **Semantic Features**: Sentiment indicators, topic classification
3. **Vector Construction**: Hash-based mapping to 1536 dimensions
4. **Normalization**: Unit vector normalization for cosine similarity

## 📊 Example Usage

### Java Client Example
```java
// Generate embedding
EmbeddingRequest request = new EmbeddingRequest();
request.setContent("Machine learning is transforming industries");
request.setTitle("ML Article");
request.setStoreDocument(true);

// Call API
EmbeddingResponse response = restTemplate.postForObject(
    "http://localhost:8080/api/embeddings/generate", 
    request, 
    EmbeddingResponse.class
);

System.out.println("Embedding dimension: " + response.getDimension());
System.out.println("Document ID: " + response.getDocumentId());
```

### cURL Examples
```bash
# Generate embedding
curl -X POST http://localhost:8080/api/embeddings/generate \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Artificial intelligence and machine learning",
    "title": "AI Document",
    "storeDocument": true
  }'

# Search similar documents
curl -X POST "http://localhost:8080/api/embeddings/search?query=artificial intelligence&limit=3"

# Get system stats
curl http://localhost:8080/api/embeddings/stats
```

## 🎯 Key Components

### CustomEmbeddingService
- Core embedding generation logic
- Feature extraction algorithms
- Vector normalization and similarity calculation

### DocumentService
- Business logic layer
- Document management
- Integration with embedding service

### VectorSearchService
- MongoDB Atlas vector search
- Fallback similarity search
- Performance optimization

### EmbeddingController
- REST API endpoints
- Request/response handling
- Validation and error handling

## 🔍 Testing

Run tests:
```bash
mvn test
```

Test embedding generation:
```java
@Test
void testEmbeddingGeneration() {
    String text = "Sample text for testing";
    List<Double> embedding = embeddingService.generateEmbedding(text);
    
    assertEquals(1536, embedding.size());
    // Verify normalization
    double norm = Math.sqrt(embedding.stream()
        .mapToDouble(x -> x * x).sum());
    assertEquals(1.0, norm, 0.01);
}
```

## 📈 Performance Considerations

- **Batch Processing**: Process multiple documents efficiently
- **Caching**: Consider caching frequently accessed embeddings
- **Indexing**: Proper MongoDB indexing for fast retrieval
- **Memory Management**: Optimize for large document collections

## 🚧 Production Deployment

1. **Environment Variables**: Use environment-specific configurations
2. **Monitoring**: Add application metrics and logging
3. **Security**: Implement authentication and authorization
4. **Scaling**: Consider horizontal scaling for high load
5. **Backup**: Regular database backups

## 📝 License

This project is licensed under the MIT License.

## 🤝 Contributing

1. Fork the repository
2. Create feature branch
3. Commit changes
4. Push to branch
5. Create Pull Request