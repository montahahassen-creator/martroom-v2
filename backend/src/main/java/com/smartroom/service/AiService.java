package com.smartroom.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.time.Duration;

@Service
public class AiService {
    private final WebClient client;

    public AiService(@Value("${smartroom.ai.url}") String aiUrl) {
        this.client = WebClient.builder().baseUrl(aiUrl).build();
    }

    public Boolean predict(double temperature, double humidity, int smoke) {
        try {
            JsonNode result = client.post().uri("/predict")
                    .bodyValue(new AiInput(temperature, humidity, smoke))
                    .retrieve().bodyToMono(JsonNode.class)
                    .block(Duration.ofSeconds(2));
            return result != null && result.has("anomaly") ? result.get("anomaly").asBoolean() : null;
        } catch (Exception ignored) {
            return null; // L'indisponibilité de l'IA ne bloque jamais l'enregistrement.
        }
    }

    public boolean isHealthy() {
        try {
            JsonNode result = client.get().uri("/health")
                    .retrieve().bodyToMono(JsonNode.class)
                    .block(Duration.ofSeconds(2));
            return result != null && "ok".equalsIgnoreCase(result.path("status").asText())
                    && result.path("model_loaded").asBoolean(false);
        } catch (Exception ignored) {
            return false;
        }
    }

    public record AiInput(double temperature, double humidity, int smoke) {}
}
