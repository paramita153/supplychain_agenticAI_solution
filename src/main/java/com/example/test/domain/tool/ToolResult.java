package com.example.test.domain.tool;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result of a tool execution
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ToolResult {
    
    /**
     * Whether the tool execution was successful
     */
    private boolean success;
    
    /**
     * The output/result from the tool
     */
    private String output;
    
    /**
     * Error message if execution failed
     */
    private String error;
    
    /**
     * Create a successful result
     */
    public static ToolResult success(String output) {
        return ToolResult.builder()
                .success(true)
                .output(output)
                .build();
    }
    
    /**
     * Create a failure result
     */
    public static ToolResult failure(String error) {
        return ToolResult.builder()
                .success(false)
                .error(error)
                .build();
    }
}
