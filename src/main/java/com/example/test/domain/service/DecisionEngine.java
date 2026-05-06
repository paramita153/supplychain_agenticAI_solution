package com.example.test.domain.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.test.domain.agent.InventoryAgent;
import com.example.test.domain.agent.RoutingAgent;
import com.example.test.domain.agent.SupplierAgent;
import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;
import com.example.test.domain.model.ShipmentState;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Decision Engine - Orchestrates multiple agents and selects best recommendation
 * Uses weighted scoring to determine final decision
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DecisionEngine {

    private final RoutingAgent routingAgent;
    private final SupplierAgent supplierAgent;
    private final InventoryAgent inventoryAgent;

    // Agent weights for scoring
    private static final double ROUTING_WEIGHT = 0.4;
    private static final double SUPPLIER_WEIGHT = 0.35;
    private static final double INVENTORY_WEIGHT = 0.25;

    /**
     * Analyze shipment event using all agents and select best recommendation
     * 
     * @param event the shipment event
     * @param state the current shipment state (may be null)
     * @return the best recommendation based on weighted scoring
     */
    public Recommendation decide(ShipmentEvent event, ShipmentState state) {
        log.info("DecisionEngine analyzing shipment: {}", event.getShipmentId());

        // Get recommendations from all agents
        Recommendation routingRec = routingAgent.analyze(event, state);
        Recommendation supplierRec = supplierAgent.analyze(event, state);
        Recommendation inventoryRec = inventoryAgent.analyze(event, state);

        // Calculate weighted scores
        double routingScore = calculateScore(routingRec, ROUTING_WEIGHT);
        double supplierScore = calculateScore(supplierRec, SUPPLIER_WEIGHT);
        double inventoryScore = calculateScore(inventoryRec, INVENTORY_WEIGHT);

        log.info("Agent scores - Routing: {:.3f}, Supplier: {:.3f}, Inventory: {:.3f}",
                routingScore, supplierScore, inventoryScore);

        // Select best recommendation (ties prefer ROUTING)
        Recommendation selected = selectBest(
                routingRec, routingScore,
                supplierRec, supplierScore,
                inventoryRec, inventoryScore
        );

        log.info("Selected recommendation from {} agent: {} (confidence: {:.2f})",
                selected.getSourceAgent(), selected.getDecision(), selected.getConfidence());

        return selected;
    }

    /**
     * Calculate weighted score for a recommendation
     * score = confidence * weight
     */
    private double calculateScore(Recommendation recommendation, double weight) {
        if (recommendation == null || recommendation.getConfidence() == null) {
            return 0.0;
        }
        return recommendation.getConfidence() * weight;
    }

    /**
     * Select best recommendation based on weighted scores
     * If tie, prefer ROUTING > SUPPLIER > INVENTORY
     */
    private Recommendation selectBest(
            Recommendation routingRec, double routingScore,
            Recommendation supplierRec, double supplierScore,
            Recommendation inventoryRec, double inventoryScore) {

        // Create scored recommendations list
        List<ScoredRecommendation> scoredList = new ArrayList<>();
        scoredList.add(new ScoredRecommendation(routingRec, routingScore, 1)); // priority 1 (highest)
        scoredList.add(new ScoredRecommendation(supplierRec, supplierScore, 2)); // priority 2
        scoredList.add(new ScoredRecommendation(inventoryRec, inventoryScore, 3)); // priority 3 (lowest)

        // Sort by score (descending), then by priority (ascending for tie-breaking)
        return scoredList.stream()
                .max(Comparator.comparing(ScoredRecommendation::getScore)
                        .thenComparing(Comparator.comparing(ScoredRecommendation::getPriority).reversed()))
                .map(ScoredRecommendation::getRecommendation)
                .orElse(routingRec); // fallback to routing
    }

    /**
     * Internal class to hold recommendation with its calculated score and priority
     */
    private static class ScoredRecommendation {
        private final Recommendation recommendation;
        private final double score;
        private final int priority; // lower number = higher priority

        public ScoredRecommendation(Recommendation recommendation, double score, int priority) {
            this.recommendation = recommendation;
            this.score = score;
            this.priority = priority;
        }

        public Recommendation getRecommendation() {
            return recommendation;
        }

        public double getScore() {
            return score;
        }

        public int getPriority() {
            return priority;
        }
    }
}
