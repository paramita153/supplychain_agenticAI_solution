package com.example.test.domain.agent.react;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result of a ReAct execution
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReActResult {
    
    /**
     * Whether the execution was successful
     */
    private boolean success;
    
    /**
     * The final answer from the agent
     */
    private String finalAnswer;
    
    /**
     * All reasoning steps taken
     */
    private List<AgentStep> steps;
    
    /**
     * Total number of steps taken
     */
    private int totalSteps;
    
    /**
     * Get the reasoning chain as a formatted string
     */
    public String getReasoningChain() {
        if (steps == null || steps.isEmpty()) {
            return "No reasoning steps";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("Reasoning Chain:\n");
        sb.append("=".repeat(50)).append("\n\n");
        
        for (AgentStep step : steps) {
            sb.append("Step ").append(step.getStepNumber()).append(":\n");
            
            if (step.getThought() != null) {
                sb.append("  THOUGHT: ").append(step.getThought()).append("\n");
            }
            
            if (step.getAction() != null) {
                sb.append("  ACTION: ").append(step.getAction()).append("\n");
                sb.append("  INPUT: ").append(step.getActionInput()).append("\n");
            }
            
            if (step.getObservation() != null) {
                sb.append("  OBSERVATION: ").append(step.getObservation()).append("\n");
            }
            
            if (step.isFinalStep()) {
                sb.append("  FINAL ANSWER: ").append(step.getFinalAnswer()).append("\n");
            }
            
            sb.append("\n");
        }
        
        return sb.toString();
    }
}
