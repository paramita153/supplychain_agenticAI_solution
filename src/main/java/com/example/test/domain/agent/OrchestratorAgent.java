package com.example.test.domain.agent;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.example.test.application.service.StateService;
import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;
import com.example.test.domain.model.ShipmentState;
import com.example.test.domain.service.DecisionEngine;
import com.example.test.domain.service.RuleEngine;

import lombok.extern.slf4j.Slf4j;

/**
 * Orchestrator Agent - Coordinates multiple specialized agents
 * Runs agents in parallel and merges their recommendations
 * Supports both simple and agentic (ReAct) modes
 */
@Slf4j
@Component
public class OrchestratorAgent {

    private final StateService stateService;
    private final RoutingAgent routingAgent;
    private final SupplierAgent supplierAgent;
    private final InventoryAgent inventoryAgent;
    private final DecisionEngine decisionEngine;
    private final RuleEngine ruleEngine;
    private final Executor executor;
    private final boolean agenticMode;

    public OrchestratorAgent(
            StateService stateService,
            RoutingAgent routingAgent,
            SupplierAgent supplierAgent,
            InventoryAgent inventoryAgent,
            DecisionEngine decisionEngine,
            RuleEngine ruleEngine,
            @Value("${agent.mode.agentic:true}") boolean agenticMode) {
        this.stateService = stateService;
        this.routingAgent = routingAgent;
        this.supplierAgent = supplierAgent;
        this.inventoryAgent = inventoryAgent;
        this.decisionEngine = decisionEngine;
        this.ruleEngine = ruleEngine;
        this.agenticMode = agenticMode;
        // Thread pool for parallel agent execution
        this.executor = Executors.newFixedThreadPool(3);
        
        log.info("OrchestratorAgent initialized in {} mode", agenticMode ? "AGENTIC (ReAct)" : "SIMPLE");
    }

    /**
     * Orchestrate the decision-making process
     * 
     * Steps:
     * 1. Load state
     * 2. Idempotency check
     * 3. Run agents in parallel
     * 4. Record each agent's decision
     * 5. Merge via DecisionEngine
     * 6. Update state with final decision
     * 7. Save state
     * 8. Return final decision
     * 
     * @param event the shipment event
     * @return final recommendation
     */
    public Recommendation orchestrate(ShipmentEvent event) {
        log.info("OrchestratorAgent starting orchestration for shipment: {}", event.getShipmentId());

        // Step 1: Load state (create if doesn't exist)
        ShipmentState state = stateService.getOrCreate(event.getShipmentId());
        log.debug("Loaded state for shipment: {}", event.getShipmentId());

        // Step 2: Idempotency check - prevent duplicate processing
        if (stateService.isDuplicateEvent(state, event.getEventId())) {
            log.warn("Duplicate event detected: {} for shipment: {}", 
                    event.getEventId(), event.getShipmentId());
            
            // Return last decision if available
            if (state.getLastDecision() != null) {
                log.info("Returning cached decision for duplicate event");
                return state.getLastDecision();
            }
        }

        // Step 3: Run agents in parallel using CompletableFuture
        log.info("Running agents in parallel ({} mode)...", agenticMode ? "AGENTIC" : "SIMPLE");
        
        CompletableFuture<Recommendation> routingFuture = CompletableFuture.supplyAsync(
                () -> {
                    try {
                        log.debug("Executing RoutingAgent");
                        return agenticMode 
                            ? routingAgent.analyzeWithReAct(event, state)
                            : routingAgent.analyze(event, state);
                    } catch (Exception e) {
                        log.error("RoutingAgent failed: {}", e.getMessage(), e);
                        return null; // Return null on failure
                    }
                },
                executor
        );

        CompletableFuture<Recommendation> supplierFuture = CompletableFuture.supplyAsync(
                () -> {
                    try {
                        log.debug("Executing SupplierAgent");
                        return agenticMode
                            ? supplierAgent.analyzeWithReAct(event, state)
                            : supplierAgent.analyze(event, state);
                    } catch (Exception e) {
                        log.error("SupplierAgent failed: {}", e.getMessage(), e);
                        return null; // Return null on failure
                    }
                },
                executor
        );

        CompletableFuture<Recommendation> inventoryFuture = CompletableFuture.supplyAsync(
                () -> {
                    try {
                        log.debug("Executing InventoryAgent");
                        return agenticMode
                            ? inventoryAgent.analyzeWithReAct(event, state)
                            : inventoryAgent.analyze(event, state);
                    } catch (Exception e) {
                        log.error("InventoryAgent failed: {}", e.getMessage(), e);
                        return null; // Return null on failure
                    }
                },
                executor
        );

        // Wait for all agents to complete
        CompletableFuture<Void> allAgents = CompletableFuture.allOf(
                routingFuture, 
                supplierFuture, 
                inventoryFuture
        );
        
        allAgents.join();
        log.info("All agents completed execution");

        // Get results
        Recommendation routingRec = routingFuture.join();
        Recommendation supplierRec = supplierFuture.join();
        Recommendation inventoryRec = inventoryFuture.join();

        // Check if all agents failed - fall back to RuleEngine
        if (routingRec == null && supplierRec == null && inventoryRec == null) {
            log.warn("All LLM agents failed - falling back to RuleEngine");
            Recommendation fallbackDecision = ruleEngine.decide(event);
            
            // Update state with fallback decision
            state.updateState(fallbackDecision);
            state.setLastProcessedEventId(event.getEventId());
            stateService.save(state);
            
            log.info("Using RuleEngine fallback decision: {}", fallbackDecision.getDecision());
            return fallbackDecision;
        }

        // Step 4: Record each agent's decision in state (only non-null ones)
        if (routingRec != null) {
            state.addAgentDecision("ROUTING", routingRec);
        }
        if (supplierRec != null) {
            state.addAgentDecision("SUPPLIER", supplierRec);
        }
        if (inventoryRec != null) {
            state.addAgentDecision("INVENTORY", inventoryRec);
        }
        log.debug("Recorded all agent decisions in state");

        // Step 5: Merge via DecisionEngine (weighted scoring)
        log.info("Merging recommendations via DecisionEngine");
        Recommendation finalDecision;
        
        try {
            finalDecision = decisionEngine.decide(event, state);
            
            // Validate final decision - use RuleEngine fallback if invalid
            if (ruleEngine.shouldUseFallback(finalDecision)) {
                log.warn("DecisionEngine produced invalid result - falling back to RuleEngine");
                finalDecision = ruleEngine.decide(event);
            } else {
                log.info("Final decision: {} from {} agent (confidence: {:.2f})",
                        finalDecision.getDecision(), 
                        finalDecision.getSourceAgent(),
                        finalDecision.getConfidence());
            }
        } catch (Exception e) {
            log.error("DecisionEngine failed: {} - falling back to RuleEngine", e.getMessage(), e);
            finalDecision = ruleEngine.decide(event);
        }

        // Step 6: Update state with final decision
        state.updateState(finalDecision);
        state.setLastProcessedEventId(event.getEventId());
        log.debug("Updated state with final decision");

        // Step 7: Save state
        stateService.save(state);
        log.info("Saved state for shipment: {}", event.getShipmentId());

        // Step 8: Return final decision
        return finalDecision;
    }
}
