package org.porwalsoft.embeddingservice.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmbeddingResponse {

    private String documentId;

    private List<Double> embedding;

    private Integer dimension;

    private String model;

    private Double processingTimeMs;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    private String status;

    private String message;
}
