package com.example.test.domain.agent.memory;

/**
 * Type of memory entry
 */
public enum MemoryType {
    /**
     * Short-term memory: Current execution context only
     */
    SHORT_TERM,
    
    /**
     * Long-term memory: Persistent learnings across executions
     */
    LONG_TERM
}
