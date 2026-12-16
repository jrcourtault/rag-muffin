package fr.drjeanjean.ragmuffin.infra.llm.dto;

public record LlmConfigDto(String baseUrl, String apiKey, String model) {
}