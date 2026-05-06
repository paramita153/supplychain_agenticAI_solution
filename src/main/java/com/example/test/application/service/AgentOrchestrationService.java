package com.example.test.application.service;

import org.springframework.stereotype.Service;

import com.example.test.domain.agent.OrchestratorAgent;
import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;
import com.example.test.domain.service.AgentOrchestrator;
import com.example.test.domain.service.RuleEngine;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Application Service for Agent Orchestration
 * Delegates to OrchestratorAgent with fallback to RuleEngine
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentOrchestrationService implements AgentOrchestrator {

    private final OrchestratorAgent orchestratorAgent;
    private final RuleEngine ruleEngine;

    /**
     * Handle shipment delay event and return a recommendation
     * 
     * Process:
     * 1. Call OrchestratorAgent to run multi-agent analysis
     * 2. If exception occurs, fall back to RuleEngine
     * 
     * @param event the shipment delay event
     * @return recommendation for handling the delay
     */
    @Override
    public Recommendation handle(ShipmentEvent event) {
        log.info("Processing shipment event: shipmentId={}, delayHours={}, route={} -> {}",
                event.getShipmentId(), event.getDelayHours(), event.getOrigin(), event.getDestination());

        try {
            // Delegate to OrchestratorAgent for multi-agent analysis
            Recommendation recommendation = orchestratorAgent.orchestrate(event);
            
            log.info("Successfully processed event via OrchestratorAgent: decision={}, confidence={:.2f}",
                    recommendation.getDecision(), recommendation.getConfidence());
            
            return recommendation;
            
        } catch (Exception e) {
            // Fall back to RuleEngine if orchestration fails
            log.error("OrchestratorAgent failed with exception: {} - falling back to RuleEngine", 
                    e.getMessage(), e);
            
            Recommendation fallbackRecommendation = ruleEngine.decide(event);
            
            log.info("Using RuleEngine fallback: decision={}", fallbackRecommendation.getDecision());
            
            return fallbackRecommendation;
        }
    }
}
