package com.example.test.infrastructure.llm;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import lombok.extern.slf4j.Slf4j;

/**
 * Deterministic LLM client implementation for demo purposes
 * Returns predictable responses based on delay hours in the prompt
 * Supports both simple JSON responses and ReAct-style agentic reasoning
 * Used when OpenAI credentials are not configured (mock mode)
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "llm.openai.enabled", havingValue = "false", matchIfMissing = true)
public class DeterministicLLMClient implements LLMClient {

    private static final Pattern DELAY_PATTERN = Pattern.compile("Delay Hours:\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern REACT_PATTERN = Pattern.compile("REASONING FORMAT|ReAct.*pattern|AVAILABLE TOOLS", Pattern.CASE_INSENSITIVE);
    private static final Pattern OBSERVATION_PATTERN = Pattern.compile("OBSERVATION:", Pattern.CASE_INSENSITIVE);
    private static final Pattern AGENT_TYPE_PATTERN = Pattern.compile("You are (?:a|an) (\\w+) Agent", Pattern.CASE_INSENSITIVE);

    private final ObjectMapper mapper = new ObjectMapper();

    public DeterministicLLMClient() {
        log.info("Deterministic LLM client initialized (MOCK MODE - OpenAI disabled)");
    }

    /**
     * Generate a deterministic response based on delay hours mentioned in the prompt
     * Supports both simple JSON and ReAct-style responses
     * 
     * @param prompt the input prompt
     * @return Response in appropriate format (simple JSON or ReAct)
     */
    @Override
    public String call(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            log.warn("Empty prompt received, returning default MONITOR decision");
            return buildJson("MONITOR", "No information provided", 0.5);
        }

        // Check if this is a ReAct-style prompt
        boolean isReActPrompt = REACT_PATTERN.matcher(prompt).find();
        boolean hasObservation = OBSERVATION_PATTERN.matcher(prompt).find();
        
        if (isReActPrompt || hasObservation) {
            return createReActResponse(prompt, hasObservation);
        } else {
            // Simple mode - just return JSON
            int delayHours = extractDelayHours(prompt);
            log.info("Extracted delay hours from prompt: {}", delayHours);
            return createSimpleResponse(delayHours);
        }
    }

    /**
     * Create a ReAct-style response with THOUGHT, ACTION, and eventually FINAL_ANSWER
     */
    private String createReActResponse(String prompt, boolean hasObservation) {
        int delayHours = extractDelayHours(prompt);
        String agentType = extractAgentType(prompt);
        
        // Count how many OBSERVATIONs are in the prompt (indicates iteration number)
        int observationCount = countOccurrences(prompt, "OBSERVATION:");
        
        log.info("🔍 DeterministicLLM: observationCount={}, agentType={}, delayHours={}", 
                observationCount, agentType, delayHours);
        
        // After 2-3 iterations, provide FINAL_ANSWER
        if (observationCount >= 2) {
            String finalAnswer = createReActFinalAnswer(delayHours, agentType);
            log.info("📤 DeterministicLLM returning FINAL_ANSWER (length={}): {}", 
                    finalAnswer.length(), finalAnswer.substring(0, Math.min(200, finalAnswer.length())));
            return finalAnswer;
        } else {
            String step = createReActStep(delayHours, agentType, observationCount);
            log.info("📤 DeterministicLLM returning STEP {}: {}", 
                    observationCount, step.substring(0, Math.min(200, step.length())));
            return step;
        }
    }
    
    /**
     * Create a ReAct reasoning step with THOUGHT and ACTION
     */
    private String createReActStep(int delayHours, String agentType, int stepNumber) {
        // Build JSON strings without escape sequences by using format strings
        String weatherJson = String.format("{%s:%s,%s:%d}", 
            quote("location"), quote("current route"),
            quote("forecastDays"), 3);
        String supplierJson = String.format("{%s:%s}", 
            quote("region"), quote("NORTH_AMERICA"));
        String inventoryJson = String.format("{%s:%s,%s:%s}", 
            quote("productId"), quote("PRODUCT"),
            quote("location"), quote("ALL"));
        String routeJson = String.format("{%s:%s,%s:%s}", 
            quote("origin"), quote("NYC"),
            quote("destination"), quote("LA"));
        String routeAltJson = String.format("{%s:%s,%s:%s}", 
            quote("origin"), quote("ALT_WAREHOUSE"),
            quote("destination"), quote("CUSTOMER"));
        String routeGenericJson = String.format("{%s:%s,%s:%s}", 
            quote("origin"), quote("ORIGIN"),
            quote("destination"), quote("DEST"));
            
        // Different steps for different agents
        if (stepNumber == 0) {
            // First step - gather initial information
            return switch (agentType) {
                case "Routing" -> "THOUGHT: I need to analyze the route conditions first. Let me check weather along the current route.\n" +
                                 "ACTION: check_weather\n" +
                                 "ACTION_INPUT: " + weatherJson;
                case "Supplier" -> "THOUGHT: I should check the current supplier's performance to assess reliability.\n" +
                                  "ACTION: query_supplier\n" +
                                  "ACTION_INPUT: " + supplierJson;
                case "Inventory" -> "THOUGHT: I need to check inventory levels across all warehouses to see alternatives.\n" +
                                   "ACTION: check_inventory\n" +
                                   "ACTION_INPUT: " + inventoryJson;
                default -> "THOUGHT: I need more information about the current situation.\n" +
                          "ACTION: check_inventory\n" +
                          "ACTION_INPUT: " + inventoryJson;
            };
        } else {
            // Second step - analyze alternatives
            return switch (agentType) {
                case "Routing" -> "THOUGHT: Now I have weather data. Let me analyze alternative routes.\n" +
                                 "ACTION: analyze_route\n" +
                                 "ACTION_INPUT: " + routeJson;
                case "Supplier" -> "THOUGHT: I have supplier data. Let me check inventory availability.\n" +
                                  "ACTION: check_inventory\n" +
                                  "ACTION_INPUT: " + inventoryJson;
                case "Inventory" -> "THOUGHT: I have inventory data. Let me check route feasibility from alternative warehouse.\n" +
                                   "ACTION: analyze_route\n" +
                                   "ACTION_INPUT: " + routeAltJson;
                default -> "THOUGHT: Let me analyze the route options.\n" +
                          "ACTION: analyze_route\n" +
                          "ACTION_INPUT: " + routeGenericJson;
            };
        }
    }
    
    /**
     * Build JSON string safely using Jackson — zero risk of escape/format issues.
     */
    private String buildJson(String decision, String reason, double confidence) {
        try {
            ObjectNode node = mapper.createObjectNode();
            node.put("decision", decision);
            node.put("reason", reason);
            node.put("confidence", confidence);
            node.put("sourceAgent", "DeterministicLLM");
            return mapper.writeValueAsString(node);
        } catch (Exception e) {
            log.error("Failed to build JSON", e);
            return "{\"decision\":\"MONITOR\",\"reason\":\"fallback\",\"confidence\":0.5}";
        }
    }

    /**
     * Build ReAct FINAL_ANSWER JSON using Jackson.
     */
    private String buildReActJson(String decision, String reason, double confidence, String... evidence) {
        try {
            ObjectNode node = mapper.createObjectNode();
            node.put("decision", decision);
            node.put("reason", reason);
            node.put("confidence", confidence);
            ArrayNode arr = node.putArray("evidence");
            for (String e : evidence) arr.add(e);
            return mapper.writeValueAsString(node);
        } catch (Exception e) {
            log.error("Failed to build ReAct JSON", e);
            return buildJson(decision, reason, confidence);
        }
    }

    /**
     * Create final ReAct answer based on delay hours and agent type
     */
    private String createReActFinalAnswer(int delayHours, String agentType) {
        String decision;
        String reason;
        double confidence;
        String[] evidence;
        
        if (delayHours >= 24) {
            decision = switch (agentType) {
                case "Routing" -> "REROUTE";
                case "Supplier" -> "SUPPLIER_SWITCH";
                case "Inventory" -> "ALLOCATE_ALTERNATIVE";
                default -> "REROUTE";
            };
            reason = String.format("Severe delay of %d hours requires immediate action. Tool analysis confirms alternative options are available and viable.", delayHours);
            confidence = 0.95;
            evidence = new String[]{
                String.format("Delay: %d hours (critical)", delayHours),
                "Tool analysis shows viable alternatives",
                "Risk of customer dissatisfaction is high"
            };
        } else if (delayHours >= 10) {
            decision = switch (agentType) {
                case "Routing" -> "REROUTE";
                case "Supplier" -> "SUPPLIER_ESCALATE";
                case "Inventory" -> "SPLIT_SHIPMENT";
                default -> "REROUTE";
            };
            reason = String.format("Significant delay of %d hours detected. Tool analysis suggests proactive measures are warranted.", delayHours);
            confidence = 0.85;
            evidence = new String[]{
                String.format("Delay: %d hours (significant)", delayHours),
                "Alternative options confirmed via tools",
                "Proactive action recommended"
            };
        } else {
            decision = "MONITOR";
            reason = String.format("Delay of %d hours is within acceptable range based on tool analysis. Continue monitoring.", delayHours);
            confidence = 0.75;
            evidence = new String[]{
                String.format("Delay: %d hours (acceptable)", delayHours),
                "Current route still viable",
                "No immediate action needed"
            };
        }
        
        String json = buildReActJson(decision, reason, confidence, evidence);
        return "THOUGHT: Based on all tool analysis, the delay is " + delayHours + " hours. Decision is clear.\n" +
               "FINAL_ANSWER: " + json;
    }
    
    /**
     * Create simple JSON response (non-ReAct mode) using Jackson.
     */
    private String createSimpleResponse(int delayHours) {
        if (delayHours >= 24) {
            return buildJson("SUPPLIER_SWITCH",
                "Severe delay of " + delayHours + " hours. Consider switching to alternative supplier.",
                0.95);
        } else if (delayHours >= 10) {
            return buildJson("REROUTE",
                "Significant delay of " + delayHours + " hours. Rerouting recommended.",
                0.85);
        } else {
            return buildJson("MONITOR",
                "Delay of " + delayHours + " hours is within acceptable range.",
                0.75);
        }
    }

    /**
     * Extract delay hours from the prompt text
     * 
     * @param prompt the prompt text
     * @return delay hours, or 0 if not found
     */
    private int extractDelayHours(String prompt) {
        Matcher matcher = DELAY_PATTERN.matcher(prompt);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException e) {
                log.warn("Failed to parse delay hours from prompt: {}", matcher.group(1));
            }
        }
        return 0;
    }
    
    /**
     * Extract agent type from prompt
     */
    private String extractAgentType(String prompt) {
        Matcher matcher = AGENT_TYPE_PATTERN.matcher(prompt);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "Unknown";
    }
    
    /**
     * Count occurrences of a substring in text
     */
    private int countOccurrences(String text, String substring) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(substring, index)) != -1) {
            count++;
            index += substring.length();
        }
        return count;
    }

    /**
     * Helper to quote a string for JSON (kept for backward compat with createReActStep)
     */
    private String quote(String str) {
        return "\"" + str + "\"";
    }
}
