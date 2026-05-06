package com.example.test.domain.tool;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * Registry of all available tools for agents
 */
@Slf4j
@Component
public class ToolRegistry {
    
    private final Map<String, Tool> tools;
    
    public ToolRegistry(List<Tool> availableTools) {
        this.tools = new HashMap<>();
        for (Tool tool : availableTools) {
            tools.put(tool.getName(), tool);
            log.info("Registered tool: {} - {}", tool.getName(), tool.getDescription());
        }
    }
    
    /**
     * Get a tool by name
     */
    public Tool getTool(String name) {
        return tools.get(name);
    }
    
    /**
     * Get all available tools
     */
    public List<Tool> getAllTools() {
        return List.copyOf(tools.values());
    }
    
    /**
     * Get formatted tool descriptions for LLM prompts
     */
    public String getToolDescriptions() {
        return tools.values().stream()
                .map(tool -> String.format("""
                        Tool: %s
                        Description: %s
                        Parameters: %s
                        """, 
                        tool.getName(), 
                        tool.getDescription(),
                        tool.getParameterSchema()))
                .collect(Collectors.joining("\n"));
    }
    
    /**
     * Get tool names only (for quick reference)
     */
    public String getToolNames() {
        return String.join(", ", tools.keySet());
    }
    
    /**
     * Execute a tool by name
     */
    public ToolResult executeTool(String toolName, String parameters) {
        Tool tool = tools.get(toolName);
        if (tool == null) {
            return ToolResult.failure("Tool not found: " + toolName);
        }
        
        try {
            return tool.execute(parameters);
        } catch (Exception e) {
            log.error("Tool execution failed: {}", toolName, e);
            return ToolResult.failure("Tool execution error: " + e.getMessage());
        }
    }
}
