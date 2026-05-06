package com.example.test.infrastructure.rag;

import org.springframework.stereotype.Component;

import com.example.test.domain.model.DelayCase;
import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;
import com.example.test.domain.model.ShipmentState;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * RAG Pipeline for context generation
 * Retrieves relevant data and formats it for LLM prompt injection
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RAGPipeline {

    private final RAGService ragService;

    /**
     * Generate formatted context string for LLM prompt injection
     * 
     * Steps:
     * 1. Retrieve context data (similar cases + past decisions)
     * 2. Format into structured context string
     * 3. Return formatted context for prompt injection
     * 
     * @param event the current shipment event
     * @param state the current shipment state (may be null)
     * @return formatted context string
     */
    public String generateContext(ShipmentEvent event, ShipmentState state) {
        if (event == null) {
            throw new IllegalArgumentException("ShipmentEvent cannot be null");
        }

        log.info("Generating RAG context for shipment: {}", event.getShipmentId());

        // Step 1: Retrieve context data
        RAGService.ContextData contextData = ragService.retrieveContextData(event, state);

        // Step 2: Format into context string
        StringBuilder context = new StringBuilder();
        
        // Add current event information
        context.append("=== CURRENT SHIPMENT EVENT ===\n");
        context.append(formatEvent(event));
        context.append("\n");

        // Add similar historical cases
        if (contextData.hasSimilarCases()) {
            context.append("\n=== SIMILAR HISTORICAL CASES ===\n");
            context.append(String.format("Found %d similar past cases:\n\n", contextData.getSimilarCasesCount()));
            
            int caseNum = 1;
            for (DelayCase delayCase : contextData.getSimilarCases()) {
                context.append(formatDelayCase(caseNum++, delayCase));
                context.append("\n");
            }
        } else {
            context.append("\n=== NO SIMILAR HISTORICAL CASES FOUND ===\n\n");
        }

        // Add past decisions for this shipment
        if (contextData.hasPastDecisions()) {
            context.append("\n=== PAST DECISIONS FOR THIS SHIPMENT ===\n");
            context.append(String.format("Previous decisions made: %d\n\n", contextData.getPastDecisionsCount()));
            
            int decisionNum = 1;
            for (Recommendation recommendation : contextData.getPastDecisions()) {
                context.append(formatRecommendation(decisionNum++, recommendation));
                context.append("\n");
            }
        } else {
            context.append("\n=== NO PAST DECISIONS FOR THIS SHIPMENT ===\n");
            context.append("This is the first decision for this shipment.\n\n");
        }

        String generatedContext = context.toString();
        log.info("Generated context with {} similar cases and {} past decisions", 
                contextData.getSimilarCasesCount(), contextData.getPastDecisionsCount());

        // Step 3: Return context for prompt injection
        return generatedContext;
    }

    /**
     * Format a shipment event into readable text
     */
    private String formatEvent(ShipmentEvent event) {
        return String.format(
                "Shipment ID: %s\n" +
                "Event ID: %s\n" +
                "Delay Hours: %d\n" +
                "Route: %s -> %s\n" +
                "Product: %s\n" +
                "Timestamp: %s",
                event.getShipmentId(),
                event.getEventId(),
                event.getDelayHours(),
                event.getOrigin(),
                event.getDestination(),
                event.getProduct(),
                event.getTimestamp()
        );
    }

    /**
     * Format a delay case into readable text
     */
    private String formatDelayCase(int caseNumber, DelayCase delayCase) {
        return String.format(
                "Case #%d:\n" +
                "  Delay: %d hours\n" +
                "  Route: %s\n" +
                "  Issue: %s\n" +
                "  Resolution: %s",
                caseNumber,
                delayCase.getDelayHours(),
                delayCase.getRoute(),
                delayCase.getIssue(),
                delayCase.getResolution()
        );
    }

    /**
     * Format a recommendation into readable text
     */
    private String formatRecommendation(int decisionNumber, Recommendation recommendation) {
        return String.format(
                "Decision #%d:\n" +
                "  Action: %s\n" +
                "  Reason: %s\n" +
                "  Confidence: %.2f\n" +
                "  Source: %s",
                decisionNumber,
                recommendation.getDecision(),
                recommendation.getReason(),
                recommendation.getConfidence(),
                recommendation.getSourceAgent()
        );
    }
}
