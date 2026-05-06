package com.example.test.domain.agent.react;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a single step in the ReAct reasoning loop
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentStep {
    
    /**
     * The agent's thought/reasoning
     */
    private String thought;
    
    /**
     * The action to take (tool name)
     */
    private String action;
    
    /**
     * Action parameters (JSON string)
     */
    private String actionInput;
    
    /**
     * The observation from executing the action
     */
    private String observation;
    
    /**
     * Step number in the reasoning chain
     */
    private int stepNumber;
    
    /**
     * Whether this is the final step
     */
    private boolean finalStep;
    
    /**
     * Final answer (only set on final step)
     */
    private String finalAnswer;
}
