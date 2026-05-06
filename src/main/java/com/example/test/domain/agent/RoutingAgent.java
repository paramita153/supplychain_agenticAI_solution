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
 * Routing Agent - Specialized in logistics optimization and path planning
 * Now supports ReAct-style agentic reasoning with tool use
 */
@Slf4j
@Component
public class RoutingAgent {

    private final RAGPipeline ragPipeline;
    private final PromptBuilder promptBuilder;
    private final LLMClient llmClient;
    private final ToolRegistry toolRegistry;
    private final MemoryService memoryService;
    private final ReActExecutor reActExecutor;
    
    private static final String AGENT_ID = "ROUTING";
    
    public RoutingAgent(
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
     * Analyze shipment event and make routing decision
     * 
     * @param event the shipment event
     * @param state the current shipment state (may be null)
     * @return routing recommendation
     */
    public Recommendation analyze(ShipmentEvent event, ShipmentState state) {
        log.info("RoutingAgent analyzing shipment: {}", event.getShipmentId());

        // Step 1: Generate context using RAG pipeline
        String context = ragPipeline.generateContext(event, state);
        log.debug("Generated context for routing analysis");

        // Step 2: Build specialized routing prompt
        String prompt = promptBuilder.buildRoutingPrompt(event, context);
        log.debug("Built routing prompt");

        // Step 3: Call LLM
        String response = llmClient.call(prompt);
        log.debug("Received LLM response: {}", response);

        // Step 4: Parse response and set source agent
        Recommendation recommendation = Recommendation.fromLLM(response);
        recommendation.setSourceAgent("ROUTING");

        log.info("RoutingAgent decision: {} with confidence {}", 
                recommendation.getDecision(), recommendation.getConfidence());

        return recommendation;
    }
    
    /**
     * Analyze with ReAct-style agentic reasoning
     * Uses tools, multi-step reasoning, and memory
     * 
     * @param event the shipment event
     * @param state the current shipment state (may be null)
     * @return routing recommendation with reasoning chain
     */
    public Recommendation analyzeWithReAct(ShipmentEvent event, ShipmentState state) {
        log.info("RoutingAgent analyzing with ReAct for shipment: {}", event.getShipmentId());
        
        if (reActExecutor == null) {
            log.warn("ReActExecutor not available, falling back to simple analysis");
            return analyze(event, state);
        }
        
        // Step 1: Get agent memory
        AgentMemory memory = memoryService.getMemory(AGENT_ID);
        memory.rememberShortTerm("shipmentId", event.getShipmentId());
        memory.rememberShortTerm("delayHours", String.valueOf(event.getDelayHours()));
        
        // Step 2: Generate RAG context
        String context = ragPipeline.generateContext(event, state);
        
        // Step 3: Get tool descriptions
        String toolDescriptions = toolRegistry.getToolDescriptions();
        
        // Step 4: Build ReAct prompt
        String prompt = promptBuilder.buildReActRoutingPrompt(
                event, context, toolDescriptions, memory.getMemorySummary());
        
        // Step 5: Execute ReAct loop
        ReActResult result = reActExecutor.execute(prompt);
        
        log.info("ReAct completed in {} steps", result.getTotalSteps());
        log.debug("Reasoning chain:\n{}", result.getReasoningChain());
        
        // Step 6: Parse final answer as Recommendation
        try {
            Recommendation recommendation = Recommendation.fromLLM(result.getFinalAnswer());
            recommendation.setSourceAgent(AGENT_ID);
            
            // Store learning
            String learning = String.format("Delay: %dh -> Decision: %s (confidence: %.2f)",
                    event.getDelayHours(), recommendation.getDecision(), recommendation.getConfidence());
            memoryService.storeLearning(AGENT_ID, "routing_patterns", learning);
            
            // Clear short-term memory
            memoryService.clearShortTermMemory(AGENT_ID);
            
            log.info("RoutingAgent ReAct decision: {} with confidence {}",
                    recommendation.getDecision(), recommendation.getConfidence());
            
            return recommendation;
            
        } catch (Exception e) {
            log.error("Failed to parse ReAct final answer as Recommendation", e);
            // Fallback to simple analysis
            return analyze(event, state);
        }
    }
}
