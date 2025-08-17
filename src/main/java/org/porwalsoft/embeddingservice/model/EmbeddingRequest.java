package org.porwalsoft.embeddingservice.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmbeddingRequest {

    @NotBlank(message = "Content cannot be blank")
    @Size(min = 1, max = 10000, message = "Content must be between 1 and 10000 characters")
    private String content;

    private String title;

    private String source;

    private Map<String, Object> metadata;

    private Boolean normalize = true;

    private Boolean storeDocument = true;
}