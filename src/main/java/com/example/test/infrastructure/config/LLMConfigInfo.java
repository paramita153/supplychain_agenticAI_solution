package com.example.test.infrastructure.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.example.test.infrastructure.llm.LLMClient;

import lombok.extern.slf4j.Slf4j;

/**
 * LLM configuration info logger
 * Logs which LLM client implementation is active at startup
 */
@Slf4j
@Component
public class LLMConfigInfo {

    private final LLMClient llmClient;
    private final boolean openAIEnabled;

    @Autowired
    public LLMConfigInfo(
            LLMClient llmClient,
            @Value("${llm.openai.enabled:false}") boolean openAIEnabled) {
        this.llmClient = llmClient;
        this.openAIEnabled = openAIEnabled;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void logLLMConfiguration() {
        String clientType = llmClient.getClass().getSimpleName();
        
        log.info("========================================");
        log.info("LLM Client Configuration:");
        log.info("  Active Implementation: {}", clientType);
        log.info("  OpenAI Enabled: {}", openAIEnabled);
        
        if (openAIEnabled) {
            log.info("  Mode: PRODUCTION - Using real OpenAI API");
        } else {
            log.info("  Mode: MOCK - Using deterministic responses");
        }
        log.info("========================================");
    }
}
