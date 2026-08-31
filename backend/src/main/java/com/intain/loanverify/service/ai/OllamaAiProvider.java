package com.intain.loanverify.service.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.Map;

/**
 * Calls a locally-running Ollama instance (POST {baseUrl}/api/generate,
 * non-streaming). Activate with app.ai.provider=ollama once you have Ollama
 * running locally with the configured model pulled, e.g.:
 *   ollama pull llama3.1
 *   ollama serve
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "ollama")
public class OllamaAiProvider implements AiProvider {

    private final WebClient webClient;
    private final String model;

    public OllamaAiProvider(@Value("${app.ai.ollama.base-url}") String baseUrl,
                             @Value("${app.ai.ollama.model}") String model) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
        this.model = model;
    }

    @Override
    public String getModelName() {
        return "ollama:" + model;
    }

    @Override
    @SuppressWarnings("unchecked")
    public String complete(String prompt) {
        try {
            Map<String, Object> body = Map.of(
                    "model", model,
                    "prompt", prompt,
                    "stream", false
            );
            Map<String, Object> response = webClient.post()
                    .uri("/api/generate")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(60))
                    .block();

            if (response == null || response.get("response") == null) {
                return "AI provider returned an empty response.";
            }
            return response.get("response").toString().trim();
        } catch (Exception ex) {
            log.error("Ollama call failed: {}", ex.getMessage());
            return "AI provider is currently unavailable (" + ex.getMessage() + "). "
                    + "Falling back message: please review this exception manually.";
        }
    }
}
