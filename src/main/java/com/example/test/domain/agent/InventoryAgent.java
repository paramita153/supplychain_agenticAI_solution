package com.example.test.domain.agent;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.example.test.domain.agent.memory.AgentMemory;
import com.example.test.domain.agent.memory.MemoryService;
import com.example.test.domain.agent.react.ReActExecutor;
import com.example.test.domain.agent.react.ReActResult;
import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;
import com.example.test.domain.model.ShipmentState;
import com.example.test.domain.tool.ToolRegistry;
import com.example.test.infrastructure.llm.LLMClient;
import com.example.test.infrastructure.llm.PromptBuilder;
import com.example.test.infrastructure.rag.RAGPipeline;

import lombok.extern.slf4j.Slf4j;

/**
 * Inventory Agent - Specialized in stock management and allocation
 * Now supports ReAct-style agentic reasoning with tool use
 */
@Slf4j
@Component
public class InventoryAgent {

    private final RAGPipeline ragPipeline;
    private final PromptBuilder promptBuilder;
    private final LLMClient llmClient;
    private final ToolRegistry toolRegistry;
    private final MemoryService memoryService;
    private final ReActExecutor reActExecutor;
    
    private static final String AGENT_ID = "INVENTORY";
    
    public InventoryAgent(
            RAGPipeline ragPipeline,
            PromptBuilder promptBuilder,
            LLMClient llmClient,
            ToolRegistry toolRegistry,
            MemoryService memoryService,
            @Autowired(required = false) ReActExecutor reActExecutor) {
        this.ragPipeline = ragPipeline;
        this.promptBuilder = promptBuilder;
        this.llmClient = llmClient;
        this.toolRegistry = toolRegistry;
        this.memoryService = memoryService;
        this.reActExecutor = reActExecutor;
    }

    /**
     * Analyze shipment event and make inventory decision
     * 
     * @param event the shipment event
     * @param state the current shipment state (may be null)
     * @return inventory recommendation
     */
    public Recommendation analyze(ShipmentEvent event, ShipmentState state) {
        log.info("InventoryAgent analyzing shipment: {}", event.getShipmentId());

        // Step 1: Generate context using RAG pipeline
        String context = ragPipeline.generateContext(event, state);
        log.debug("Generated context for inventory analysis");

        // Step 2: Build specialized inventory prompt
        String prompt = promptBuilder.buildInventoryPrompt(event, context);
        log.debug("Built inventory prompt");

        // Step 3: Call LLM
        String response = llmClient.call(prompt);
        log.debug("Received LLM response: {}", response);

        // Step 4: Parse response and set source agent
        Recommendation recommendation = Recommendation.fromLLM(response);
        recommendation.setSourceAgent("INVENTORY");

        log.info("InventoryAgent decision: {} with confidence {}", 
                recommendation.getDecision(), recommendation.getConfidence());

        return recommendation;
    }
    
    /**
     * Analyze with ReAct-style agentic reasoning
     */
    public Recommendation analyzeWithReAct(ShipmentEvent event, ShipmentState state) {
        log.info("InventoryAgent analyzing with ReAct for shipment: {}", event.getShipmentId());
        
        if (reActExecutor == null) {
            log.warn("ReActExecutor not available, falling back to simple analysis");
            return analyze(event, state);
        }
        
        AgentMemory memory = memoryService.getMemory(AGENT_ID);
        memory.rememberShortTerm("origin", event.getOrigin());
        memory.rememberShortTerm("destination", event.getDestination());
        
        String context = ragPipeline.generateContext(event, state);
        String toolDescriptions = toolRegistry.getToolDescriptions();
        
        String prompt = promptBuilder.buildReActInventoryPrompt(
                event, context, toolDescriptions, memory.getMemorySummary());
        
        ReActResult result = reActExecutor.execute(prompt);
        
        log.info("ReAct completed in {} steps", result.getTotalSteps());
        log.debug("Reasoning chain:\n{}", result.getReasoningChain());
        
        try {
            Recommendation recommendation = Recommendation.fromLLM(result.getFinalAnswer());
            recommendation.setSourceAgent(AGENT_ID);
            
            String learning = String.format("Route: %s->%s, Delay: %dh -> Decision: %s",
                    event.getOrigin(), event.getDestination(), event.getDelayHours(), recommendation.getDecision());
            memoryService.storeLearning(AGENT_ID, "inventory_patterns", learning);
            
            memoryService.clearShortTermMemory(AGENT_ID);
            
            log.info("InventoryAgent ReAct decision: {} with confidence {}",
                    recommendation.getDecision(), recommendation.getConfidence());
            
            return recommendation;
            
        } catch (Exception e) {
            log.error("Failed to parse ReAct final answer", e);
            return analyze(event, state);
        }
    }
}
