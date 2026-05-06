package com.example.test.infrastructure.llm;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@ConditionalOnProperty(name = "llm.openai.enabled", havingValue = "true")
public class OpenAILLMClient implements LLMClient {

    private final String apiUrl;
    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OpenAILLMClient(
            @Value("${llm.openai.api-url}") String apiUrl,
            @Value("${llm.openai.api-key}") String apiKey,
            @Value("${llm.openai.model:gpt-4o-mini}") String model) {

        this.apiUrl = apiUrl+model+"/chat/completions?api-version=2025-01-01-preview"; 
        this.apiKey = apiKey;
        this.model = model;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();

        log.info("OpenAI LLM client initialized with model: {}", model);
    }

    @Override
    public String call(String prompt) {

        if (prompt == null || prompt.trim().isEmpty()) {
            throw new IllegalArgumentException("Prompt cannot be empty");
        }

        try {
            String requestBody = buildRequestBody(prompt);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .timeout(Duration.ofSeconds(60))
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("OpenAI API error: {} -> {}", response.statusCode(), response.body());
                throw new RuntimeException("LLM call failed");
            }

            return extractContent(response.body());

        } catch (Exception e) {
            log.error("LLM call failed", e);
            throw new RuntimeException(e);
        }
    }

    /**
     * Build request safely using ObjectMapper
     */
    private String buildRequestBody(String prompt) throws Exception {

        var root = objectMapper.createObjectNode();
        root.put("model", model);
        root.put("temperature", 0.2);
        root.put("max_tokens", 500);

        var messages = objectMapper.createArrayNode();

        messages.add(objectMapper.createObjectNode()
                .put("role", "system")
                .put("content",
                        "You are a logistics AI. Return ONLY valid JSON. No text, no markdown.\n" +
                        "{ \"decision\": \"...\", \"reason\": \"...\", \"confidence\": 0.0 }"
                ));

        messages.add(objectMapper.createObjectNode()
                .put("role", "user")
                .put("content", prompt));

        root.set("messages", messages);

        return objectMapper.writeValueAsString(root);
    }

    /**
     * Extract LLM content safely using JSON parsing
     */
    private String extractContent(String responseBody) {

        try {
            JsonNode root = objectMapper.readTree(responseBody);

            String content = root
                    .path("choices")
                    .get(0)
                    .path("message")
                    .path("content")
                    .asText();

            return sanitizeLLMOutput(content);

        } catch (JsonProcessingException e) {
            log.error("Failed to parse LLM response, returning raw", e);
            return responseBody;
        }
    }

    /**
     * Clean LLM output (VERY IMPORTANT)
     */
    private String sanitizeLLMOutput(String content) {

        if (content == null) return "{}";

        // Remove markdown
        content = content.replaceAll("```json", "")
                         .replaceAll("```", "");

        // Extract JSON block
        var matcher = java.util.regex.Pattern
                .compile("\\{.*\\}", java.util.regex.Pattern.DOTALL)
                .matcher(content);

        if (matcher.find()) {
            return matcher.group();
        }

        log.warn("No valid JSON found in LLM output: {}", content);
        return "{}";
    }
}