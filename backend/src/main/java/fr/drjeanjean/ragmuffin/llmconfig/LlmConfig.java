package fr.drjeanjean.ragmuffin.llmconfig;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LlmConfig {

    @Column(name = "llm_base_url", nullable = false)
    private String baseUrl;

    @Column(name = "llm_api_key")
    private String apiKey;

    @Column(name = "llm_model", nullable = false)
    private String model;

    @Builder
    private LlmConfig(String baseUrl, String apiKey, String model) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
    }

    public void update(String baseUrl, String apiKey, String model) {
        this.baseUrl = baseUrl;
        this.apiKey = (apiKey != null && !apiKey.isBlank()) ? apiKey : this.apiKey;
        this.model = model;
    }
}
