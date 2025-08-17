package org.porwalsoft.embeddingservice.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(collection = "documents")
public class DocumentEntity {

    @Id
    private String id;

    @Indexed
    private String title;

    private String content;

    @Indexed
    private String source;

    private List<Double> embedding;

    private Map<String, Object> metadata;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    private Integer embeddingDimension;

    private String embeddingModel;

    // Helper methods
    public void updateTimestamp() {
        this.updatedAt = LocalDateTime.now();
    }
}