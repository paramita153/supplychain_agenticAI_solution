package com.example.test.domain.agent.memory;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A single memory entry
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemoryEntry {
    
    /**
     * Memory key/identifier
     */
    private String key;
    
    /**
     * Memory value/content
     */
    private String value;
    
    /**
     * When this memory was created
     */
    private LocalDateTime timestamp;
    
    /**
     * Type of memory
     */
    private MemoryType memoryType;
}
