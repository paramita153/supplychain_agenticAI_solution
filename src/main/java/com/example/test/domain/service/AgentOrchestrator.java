package com.example.test.domain.service;

import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;

/**
 * Domain service interface for agent orchestration
 */
public interface AgentOrchestrator {
    
    /**
     * Handle shipment delay event and generate recommendation
     * 
     * @param event the shipment delay event
     * @return recommendation for handling the delay
     */
    Recommendation handle(ShipmentEvent event);
}
