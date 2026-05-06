package com.example.test.infrastructure.llm;

/**
 * Interface for LLM (Large Language Model) client implementations
 */
public interface LLMClient {
    
    /**
     * Call the LLM with a prompt and get a response
     * 
     * @param prompt the input prompt to send to the LLM
     * @return the LLM's response as a string
     */
    String call(String prompt);
}
