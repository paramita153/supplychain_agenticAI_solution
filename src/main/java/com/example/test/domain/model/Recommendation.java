package com.example.test.domain.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "AI-powered recommendation for handling shipment delay")
public class Recommendation {
    @Schema(description = "Recommended action to take", 
            example = "REROUTE", 
            allowableValues = {"REROUTE", "SUPPLIER_SWITCH", "MONITOR", "NOTIFY_CUSTOMER", "EXPEDITE", "HOLD"})
    private String decision;
    
    @Schema(description = "Detailed explanation for the recommendation", 
            example = "Delay of 15 hours exceeds threshold. Rerouting through alternative logistics path recommended.")
    private String reason;
    
    @Schema(description = "Confidence score for the recommendation (0.0 to 1.0)", 
            example = "0.85", 
            minimum = "0.0", 
            maximum = "1.0")
    private Double confidence;
    
    @Schema(description = "Source agent that generated this recommendation", 
            example = "ROUTING", 
            allowableValues = {"ROUTING", "SUPPLIER", "INVENTORY", "RULE_ENGINE", "DeterministicLLM"})
    private String sourceAgent;

    /**
     * Parse LLM JSON response and create a Recommendation instance.
     * Expected JSON format: 
     * {
     *   "decision": "REROUTE",
     *   "reason": "Severe delay detected",
     *   "confidence": 0.95,
     *   "sourceAgent": "DelayAgent"
     * }
     * 
     * @param json the JSON response from LLM
     * @return Recommendation instance
     * @throws IllegalArgumentException if JSON is invalid
     */
    public static Recommendation fromLLM(String json) {
        if (json == null || json.trim().isEmpty()) {
            throw new IllegalArgumentException("LLM JSON response cannot be null or empty");
        }

        // Log the raw input for debugging
        System.out.println("🔍 Recommendation.fromLLM input (length=" + json.length() + "): " + 
                json.substring(0, Math.min(300, json.length())));

        // Extract the first balanced JSON object from the input.
        // This tolerates extra text before/after the JSON (e.g. THOUGHT: prefix).
        String extracted = extractFirstJsonObject(json);
        
        System.out.println("✂️  Extracted JSON (length=" + extracted.length() + "): " + 
                extracted.substring(0, Math.min(300, extracted.length())));

        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(extracted);
            
            return Recommendation.builder()
                    .decision(rootNode.has("decision") ? rootNode.get("decision").asText() : null)
                    .reason(rootNode.has("reason") ? rootNode.get("reason").asText() : null)
                    .confidence(rootNode.has("confidence") ? rootNode.get("confidence").asDouble() : 0.0)
                    .sourceAgent(rootNode.has("sourceAgent") ? rootNode.get("sourceAgent").asText() : "Unknown")
                    .build();
        } catch (JsonProcessingException e) {
            String preview = extracted.length() > 200 ? extracted.substring(0, 200) + "..." : extracted;
            throw new IllegalArgumentException("Failed to parse LLM JSON response: " + e.getMessage() + "\nJSON preview: " + preview, e);
        }
    }

    /**
     * Extract the first balanced JSON object from a string.
     * Handles cases where LLM output contains extra text around the JSON.
     */
    private static String extractFirstJsonObject(String text) {
        int start = text.indexOf('{');
        if (start < 0) return text.trim();
        int depth = 0;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return text.substring(start, i + 1);
        }
        // No matching closing brace — return everything from first '{'
        return text.substring(start).trim();
    }

    /**
     * Parse LLM text response and create a Recommendation instance.
     * Expected format: "DECISION: <decision>\nREASON: <reason>\nCONFIDENCE: <confidence>\nSOURCE_AGENT: <sourceAgent>"
     * 
     * @param llmResponse the raw text response from LLM
     * @return Recommendation instance
     */
    public static Recommendation fromLLMResponse(String llmResponse) {
        if (llmResponse == null || llmResponse.trim().isEmpty()) {
            throw new IllegalArgumentException("LLM response cannot be null or empty");
        }

        Recommendation.RecommendationBuilder builder = Recommendation.builder();
        
        String[] lines = llmResponse.split("\n");
        for (String line : lines) {
            String trimmedLine = line.trim();
            if (trimmedLine.startsWith("DECISION:")) {
                builder.decision(trimmedLine.substring("DECISION:".length()).trim());
            } else if (trimmedLine.startsWith("REASON:")) {
                builder.reason(trimmedLine.substring("REASON:".length()).trim());
            } else if (trimmedLine.startsWith("CONFIDENCE:")) {
                String confidenceStr = trimmedLine.substring("CONFIDENCE:".length()).trim();
                try {
                    builder.confidence(Double.valueOf(confidenceStr));
                } catch (NumberFormatException e) {
                    builder.confidence(0.0);
                }
            } else if (trimmedLine.startsWith("SOURCE_AGENT:")) {
                builder.sourceAgent(trimmedLine.substring("SOURCE_AGENT:".length()).trim());
            }
        }
        
        return builder.build();
    }
}
