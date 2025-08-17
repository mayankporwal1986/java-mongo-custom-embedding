package org.porwalsoft.embeddingservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "embedding")
public class EmbeddingConfig {

    private Integer dimension = 1536;

    private Integer vocabularySize = 50000;

    private Integer ngramSize = 3;

    private Integer minWordFrequency = 2;

    private Boolean useIdf = true;

    private Boolean normalizeVectors = true;
}