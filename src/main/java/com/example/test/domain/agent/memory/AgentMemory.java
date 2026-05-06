package com.example.test.domain.agent.memory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import lombok.Data;

/**
 * Agent memory for storing context and learnings
 * Supports both short-term (current execution) and long-term (historical) memory
 */
@Data
public class AgentMemory {
    
    /**
     * Short-term memory: Current execution context
     */
    private List<MemoryEntry> shortTermMemory;
    
    /**
     * Long-term memory: Historical patterns and learnings
     */
    private Map<String, List<MemoryEntry>> longTermMemory;
    
    /**
     * Agent identifier
     */
    private String agentId;
    
    /**
     * Creation timestamp
     */
    private LocalDateTime createdAt;
    
    public AgentMemory(String agentId) {
        this.agentId = agentId;
        this.shortTermMemory = new ArrayList<>();
        this.longTermMemory = new ConcurrentHashMap<>();
        this.createdAt = LocalDateTime.now();
    }
    
    /**
     * Add to short-term memory (current execution)
     */
    public void rememberShortTerm(String key, String value) {
        shortTermMemory.add(MemoryEntry.builder()
                .key(key)
                .value(value)
                .timestamp(LocalDateTime.now())
                .memoryType(MemoryType.SHORT_TERM)
                .build());
    }
    
    /**
     * Add to long-term memory (persistent learnings)
     */
    public void rememberLongTerm(String category, String key, String value) {
        longTermMemory.computeIfAbsent(category, k -> new ArrayList<>())
                .add(MemoryEntry.builder()
                        .key(key)
                        .value(value)
                        .timestamp(LocalDateTime.now())
                        .memoryType(MemoryType.LONG_TERM)
                        .build());
    }
    
    /**
     * Retrieve from short-term memory
     */
    public String recallShortTerm(String key) {
        return shortTermMemory.stream()
                .filter(entry -> entry.getKey().equals(key))
                .map(MemoryEntry::getValue)
                .reduce((first, second) -> second) // Get most recent
                .orElse(null);
    }
    
    /**
     * Retrieve from long-term memory
     */
    public List<MemoryEntry> recallLongTerm(String category) {
        return longTermMemory.getOrDefault(category, new ArrayList<>());
    }
    
    /**
     * Clear short-term memory (after execution completes)
     */
    public void clearShortTerm() {
        shortTermMemory.clear();
    }
    
    /**
     * Get formatted memory summary for prompts
     */
    public String getMemorySummary() {
        StringBuilder sb = new StringBuilder();
        
        // Short-term memory
        if (!shortTermMemory.isEmpty()) {
            sb.append("Current Context:\n");
            for (MemoryEntry entry : shortTermMemory) {
                sb.append("  - ").append(entry.getKey()).append(": ")
                  .append(entry.getValue()).append("\n");
            }
        }
        
        // Long-term memory (recent patterns)
        if (!longTermMemory.isEmpty()) {
            sb.append("\nLearned Patterns:\n");
            longTermMemory.forEach((category, entries) -> {
                sb.append("  Category: ").append(category).append("\n");
                // Show only recent entries (last 5)
                entries.stream()
                        .skip(Math.max(0, entries.size() - 5))
                        .forEach(entry -> sb.append("    - ")
                                .append(entry.getValue()).append("\n"));
            });
        }
        
        return sb.toString();
    }
}
