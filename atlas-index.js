# MongoDB Atlas Vector Search Index Creation Script
# atlas-index.js

// MongoDB Atlas Vector Search Index for embeddings
{
  "mappings": {
    "dynamic": true,
    "fields": {
      "embedding": {
        "dimensions": 1536,
        "similarity": "cosine",
        "type": "knnVector"
      },
      "title": {
        "type": "string"
      },
      "source": {
        "type": "string"
      },
      "createdAt": {
        "type": "date"
      }
    }
  }
}