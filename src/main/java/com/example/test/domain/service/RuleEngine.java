package com.example.test.domain.service;

import org.springframework.stereotype.Service;

import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;

import lombok.extern.slf4j.Slf4j;

/**
 * Rule Engine - Deterministic fallback logic for decision-making
 * Used when LLM is unavailable or fails
 */
@Slf4j
@Service
public class RuleEngine {

    /**
     * Make decision using simple rule-based logic
     * 
     * Rules:
     * - delay > 24 hours -> SUPPLIER_SWITCH
     * - delay > 10 hours -> REROUTE
     * - else -> MONITOR
     * 
     * @param event the shipment event
     * @return rule-based recommendation
     */
    public Recommendation decide(ShipmentEvent event) {
        log.info("RuleEngine making decision for shipment: {} with delay: {} hours",
                event.getShipmentId(), event.getDelayHours());

        int delayHours = event.getDelayHours();
        String decision;
        String reason;
        double confidence;

        if (delayHours > 24) {
            decision = "SUPPLIER_SWITCH";
            reason = String.format("Delay of %d hours exceeds 24-hour threshold. " +
                    "Consider switching to alternative supplier to prevent further delays.", 
                    delayHours);
            confidence = 0.85;
            log.debug("RuleEngine decision: SUPPLIER_SWITCH (delay > 24 hours)");
        } else if (delayHours > 10) {
            decision = "REROUTE";
            reason = String.format("Delay of %d hours exceeds 10-hour threshold. " +
                    "Rerouting through alternative logistics path recommended.", 
                    delayHours);
            confidence = 0.75;
            log.debug("RuleEngine decision: REROUTE (delay > 10 hours)");
        } else {
            decision = "MONITOR";
            reason = String.format("Delay of %d hours is within acceptable limits. " +
                    "Continue monitoring situation without intervention.", 
                    delayHours);
            confidence = 0.65;
            log.debug("RuleEngine decision: MONITOR (delay <= 10 hours)");
        }

        Recommendation recommendation = Recommendation.builder()
                .decision(decision)
                .reason(reason)
                .confidence(confidence)
                .sourceAgent("RULE_ENGINE")
                .build();

        log.info("RuleEngine recommendation: {} with confidence {:.2f}", decision, confidence);

        return recommendation;
    }

    /**
     * Check if rule engine should be used as fallback
     * Returns true if the recommendation appears to be invalid or from a failed LLM call
     */
    public boolean shouldUseFallback(Recommendation recommendation) {
        if (recommendation == null) {
            return true;
        }
        
        // Check for invalid confidence
        if (recommendation.getConfidence() == null || 
            recommendation.getConfidence() < 0.0 || 
            recommendation.getConfidence() > 1.0) {
            return true;
        }
        
        // Check for empty decision
        if (recommendation.getDecision() == null || 
            recommendation.getDecision().trim().isEmpty()) {
            return true;
        }
        
        return false;
    }
}
