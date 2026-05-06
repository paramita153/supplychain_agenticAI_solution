package com.example.test.domain.agent.memory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * Manages memory for all agents
 */
@Slf4j
@Component
public class MemoryService {
    
    private final Map<String, AgentMemory> agentMemories;
    
    public MemoryService() {
        this.agentMemories = new ConcurrentHashMap<>();
    }
    
    /**
     * Get or create memory for an agent
     */
    public AgentMemory getMemory(String agentId) {
        return agentMemories.computeIfAbsent(agentId, AgentMemory::new);
    }
    
    /**
     * Store a learning in long-term memory
     */
    public void storeLearning(String agentId, String category, String learning) {
        AgentMemory memory = getMemory(agentId);
        memory.rememberLongTerm(category, "learning", learning);
        log.debug("Stored learning for agent {}: {}", agentId, learning);
    }
    
    /**
     * Retrieve learnings from long-term memory
     */
    public String getLearnings(String agentId, String category) {
        AgentMemory memory = agentMemories.get(agentId);
        if (memory == null) {
            return "No prior learnings";
        }
        
        var entries = memory.recallLongTerm(category);
        if (entries.isEmpty()) {
            return "No prior learnings in this category";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("Prior Learnings (").append(category).append("):\n");
        entries.forEach(entry -> sb.append("- ").append(entry.getValue()).append("\n"));
        
        return sb.toString();
    }
    
    /**
     * Clear short-term memory for an agent
     */
    public void clearShortTermMemory(String agentId) {
        AgentMemory memory = agentMemories.get(agentId);
        if (memory != null) {
            memory.clearShortTerm();
            log.debug("Cleared short-term memory for agent: {}", agentId);
        }
    }
}
