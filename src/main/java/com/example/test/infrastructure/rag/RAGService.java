package com.example.test.infrastructure.rag;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.test.domain.model.DelayCase;
import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;
import com.example.test.domain.model.ShipmentState;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * RAG (Retrieval-Augmented Generation) Service
 * Retrieves relevant context data for decision making
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RAGService {

    private final VectorStoreClient vectorStore;
    private static final int DEFAULT_TOP_K = 3;

    /**
     * Retrieve context data for a shipment event including historical cases and past decisions
     * 
     * @param event the current shipment event
     * @param state the current shipment state (may be null for first event)
     * @return context data containing similar cases and decision history
     */
    public ContextData retrieveContextData(ShipmentEvent event, ShipmentState state) {
        if (event == null) {
            throw new IllegalArgumentException("ShipmentEvent cannot be null");
        }

        log.info("Retrieving context data for shipment: {}, delayHours: {}", 
                event.getShipmentId(), event.getDelayHours());

        // Build search query from event details
        String query = buildSearchQuery(event);
        
        // Retrieve similar historical cases from vector store
        List<DelayCase> similarCases = vectorStore.search(query, DEFAULT_TOP_K);
        log.info("Found {} similar historical cases", similarCases.size());

        // Extract past decisions from state if available
        List<Recommendation> pastDecisions = (state != null && state.getDecisionHistory() != null) 
                ? state.getDecisionHistory() 
                : List.of();
        
        log.info("Including {} past decisions in context", pastDecisions.size());

        return ContextData.builder()
                .similarCases(similarCases)
                .pastDecisions(pastDecisions)
                .queryUsed(query)
                .build();
    }

    /**
     * Build a search query string from shipment event details
     * 
     * @param event the shipment event
     * @return formatted query string
     */
    private String buildSearchQuery(ShipmentEvent event) {
        StringBuilder query = new StringBuilder();
        
        if (event.getDelayHours() != null) {
            query.append(event.getDelayHours()).append(" hours delay");
        }
        
        if (event.getOrigin() != null && event.getDestination() != null) {
            if (query.length() > 0) {
                query.append(" on route ");
            }
            query.append(event.getOrigin())
                 .append(" to ")
                 .append(event.getDestination());
        }
        
        if (event.getProduct() != null) {
            query.append(" product: ").append(event.getProduct());
        }
        
        return query.toString();
    }

    /**
     * Context data structure containing retrieved information
     */
    @Data
    @Builder
    @AllArgsConstructor
    public static class ContextData {
        private List<DelayCase> similarCases;
        private List<Recommendation> pastDecisions;
        private String queryUsed;

        /**
         * Check if there are any similar cases available
         */
        public boolean hasSimilarCases() {
            return similarCases != null && !similarCases.isEmpty();
        }

        /**
         * Check if there are any past decisions available
         */
        public boolean hasPastDecisions() {
            return pastDecisions != null && !pastDecisions.isEmpty();
        }

        /**
         * Get count of similar cases
         */
        public int getSimilarCasesCount() {
            return similarCases != null ? similarCases.size() : 0;
        }

        /**
         * Get count of past decisions
         */
        public int getPastDecisionsCount() {
            return pastDecisions != null ? pastDecisions.size() : 0;
        }
    }
}
