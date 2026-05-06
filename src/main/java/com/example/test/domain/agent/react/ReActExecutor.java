package com.example.test.domain.agent.react;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.example.test.domain.tool.ToolRegistry;
import com.example.test.domain.tool.ToolResult;
import com.example.test.infrastructure.llm.LLMClient;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ReAct (Reasoning + Acting) Agent Executor
 * Implements the ReAct pattern: Think → Act → Observe → Repeat
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReActExecutor {
    
    private final LLMClient llmClient;
    private final ToolRegistry toolRegistry;
    
    // Regex patterns for parsing LLM responses
    private static final Pattern THOUGHT_PATTERN = Pattern.compile("THOUGHT:\\s*(.+?)(?=ACTION:|FINAL_ANSWER:|$)", Pattern.DOTALL);
    private static final Pattern ACTION_PATTERN = Pattern.compile("ACTION:\\s*(.+?)(?=\\n|$)");
    // Updated ACTION_INPUT to match everything until newline followed by keyword, or end of string
    private static final Pattern ACTION_INPUT_PATTERN = Pattern.compile("ACTION_INPUT:\\s*(.+?)(?=\\n(?:THOUGHT:|ACTION:|FINAL_ANSWER:)|$)", Pattern.DOTALL);
    private static final Pattern FINAL_ANSWER_PATTERN = Pattern.compile("FINAL_ANSWER:\\s*(.+?)$", Pattern.DOTALL);
    
    private static final int MAX_ITERATIONS = 10;
    
    /**
     * Execute the ReAct loop with a prompt
     * 
     * @param prompt The initial prompt with task and tools
     * @return The final result with reasoning chain
     */
    public ReActResult execute(String prompt) {
        log.info("Starting ReAct execution");
        
        List<AgentStep> steps = new ArrayList<>();
        String scratchpad = "";
        
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            log.debug("ReAct iteration: {}", i + 1);
            
            // Build full prompt with history
            String fullPrompt = prompt + "\n\n" + scratchpad;
            
            // Get LLM response
            String response = llmClient.call(fullPrompt);
            log.debug("LLM response: {}", response);
            
            // Parse response
            AgentStep step = parseResponse(response, i + 1);
            steps.add(step);
            
            // Check if this is the final answer
            if (step.isFinalStep()) {
                log.info("ReAct completed in {} steps", i + 1);
                return ReActResult.builder()
                        .success(true)
                        .finalAnswer(step.getFinalAnswer())
                        .steps(steps)
                        .totalSteps(i + 1)
                        .build();
            }
            
            // Execute action
            if (step.getAction() != null && !step.getAction().isEmpty()) {
                // actionInput already extracted as a balanced JSON object by extractJsonInput()
                String actionInput = step.getActionInput() != null ? step.getActionInput() : "{}";
                log.debug("Executing action [{}] with input: [{}]", step.getAction(), actionInput);
                
                ToolResult toolResult = toolRegistry.executeTool(
                        step.getAction(), 
                        actionInput);
                
                String observation = toolResult.isSuccess() 
                        ? toolResult.getOutput() 
                        : "ERROR: " + toolResult.getError();
                
                step.setObservation(observation);
                log.debug("Tool result: {}", observation);
                
                // Update scratchpad
                scratchpad += formatStep(step);
            } else {
                log.warn("No action found in LLM response, might be malformed");
                // Try to continue with what we have
                scratchpad += "\nTHOUGHT: " + step.getThought() + "\n";
            }
        }
        
        // Max iterations reached
        log.warn("ReAct reached max iterations without final answer");
        return ReActResult.builder()
                .success(false)
                .finalAnswer("Maximum iterations reached without conclusive answer. Last reasoning: " + 
                        (steps.isEmpty() ? "none" : steps.get(steps.size() - 1).getThought()))
                .steps(steps)
                .totalSteps(MAX_ITERATIONS)
                .build();
    }
    
    /**
     * Parse LLM response into an AgentStep
     */
    private AgentStep parseResponse(String response, int stepNumber) {
        log.debug("🔍 Parsing LLM response (length={}): {}", 
                response.length(), response.substring(0, Math.min(300, response.length())));
        
        AgentStep step = AgentStep.builder()
                .stepNumber(stepNumber)
                .build();
        
        // Check for final answer first
        int finalIdx = response.indexOf("FINAL_ANSWER:");
        if (finalIdx >= 0) {
            log.debug("📌 Found FINAL_ANSWER at index {}", finalIdx);
            step.setFinalStep(true);
            // Use brace-matching to extract the JSON reliably
            int jsonStart = response.indexOf('{', finalIdx);
            if (jsonStart >= 0) {
                log.debug("📌 Found JSON start '{' at index {}", jsonStart);
                int depth = 0;
                for (int i = jsonStart; i < response.length(); i++) {
                    char c = response.charAt(i);
                    if (c == '{') depth++;
                    else if (c == '}') {
                        depth--;
                        if (depth == 0) {
                            String extracted = response.substring(jsonStart, i + 1);
                            log.debug("✅ Extracted JSON (length={}): {}", 
                                    extracted.length(), extracted.substring(0, Math.min(200, extracted.length())));
                            step.setFinalAnswer(extracted);
                            break;
                        }
                    }
                }
            }
            if (step.getFinalAnswer() == null) {
                // No JSON found after FINAL_ANSWER — take everything after the label
                String fallback = response.substring(finalIdx + "FINAL_ANSWER:".length()).trim();
                log.warn("⚠️  No balanced JSON found, using fallback: {}", 
                        fallback.substring(0, Math.min(100, fallback.length())));
                step.setFinalAnswer(fallback);
            }
            // Extract thought if present
            Matcher thoughtMatcher = THOUGHT_PATTERN.matcher(response);
            if (thoughtMatcher.find()) {
                step.setThought(thoughtMatcher.group(1).trim());
            }
            return step;
        }
        
        // Parse thought
        Matcher thoughtMatcher = THOUGHT_PATTERN.matcher(response);
        if (thoughtMatcher.find()) {
            step.setThought(thoughtMatcher.group(1).trim());
        }
        
        // Parse action
        Matcher actionMatcher = ACTION_PATTERN.matcher(response);
        if (actionMatcher.find()) {
            step.setAction(actionMatcher.group(1).trim());
        }
        
        // Parse action input: extract balanced JSON object after ACTION_INPUT:
        step.setActionInput(extractJsonInput(response));
        
        return step;
    }
    
    /**
     * Extract the JSON object following ACTION_INPUT: by matching balanced braces.
     * This is more robust than regex lookahead which can fail on embedded quotes.
     */
    private String extractJsonInput(String response) {
        int labelIndex = response.indexOf("ACTION_INPUT:");
        if (labelIndex < 0) {
            return "{}";
        }
        int start = response.indexOf('{', labelIndex);
        if (start < 0) {
            return "{}";
        }
        int depth = 0;
        for (int i = start; i < response.length(); i++) {
            char c = response.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return response.substring(start, i + 1);
                }
            }
        }
        // No matching closing brace — return empty object
        log.warn("Could not find balanced JSON in ACTION_INPUT, using empty object");
        return "{}";
    }

    /**
     * Format a step for the scratchpad
     */
    private String formatStep(AgentStep step) {
        StringBuilder sb = new StringBuilder();
        
        if (step.getThought() != null) {
            sb.append("\nTHOUGHT: ").append(step.getThought());
        }
        
        if (step.getAction() != null) {
            sb.append("\nACTION: ").append(step.getAction());
        }
        
        if (step.getActionInput() != null) {
            sb.append("\nACTION_INPUT: ").append(step.getActionInput());
        }
        
        if (step.getObservation() != null) {
            sb.append("\nOBSERVATION: ").append(step.getObservation());
        }
        
        sb.append("\n");
        
        return sb.toString();
    }
}
