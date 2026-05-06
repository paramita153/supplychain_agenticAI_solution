package com.example.test.domain.tool;

/**
 * Tool interface for agentic AI
 * Agents can call tools to gather information and take actions
 */
public interface Tool {
    
    /**
     * Get the name of the tool (used by LLM to select it)
     */
    String getName();
    
    /**
     * Get description of what the tool does
     */
    String getDescription();
    
    /**
     * Get parameter schema (JSON schema format)
     */
    String getParameterSchema();
    
    /**
     * Execute the tool with given parameters
     * 
     * @param parameters JSON string with tool parameters
     * @return tool execution result
     */
    ToolResult execute(String parameters);
}
