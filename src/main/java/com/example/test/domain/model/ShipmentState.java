package com.example.test.domain.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentState {
    
    private String shipmentId;
    
    @Builder.Default
    private ShipmentStatus status = ShipmentStatus.CREATED;
    
    private Recommendation lastDecision;
    
    @Builder.Default
    private List<Recommendation> decisionHistory = new ArrayList<>();
    
    private String lastProcessedEventId;
    
    @Builder.Default
    private Map<String, Recommendation> agentSnapshots = new HashMap<>();
    
    private LocalDateTime updatedAt;
    
    /**
     * Check if the shipment processing is completed
     * 
     * @return true if status is CLOSED, false otherwise
     */
    public boolean isCompleted() {
        return status == ShipmentStatus.CLOSED;
    }
    
    /**
     * Update the shipment state with a new recommendation
     * 
     * @param recommendation the new recommendation to apply
     */
    public void updateState(Recommendation recommendation) {
        if (recommendation == null) {
            throw new IllegalArgumentException("Recommendation cannot be null");
        }
        
        this.lastDecision = recommendation;
        this.decisionHistory.add(recommendation);
        this.updatedAt = LocalDateTime.now();
        
        // Update status based on decision
        if (recommendation.getDecision() != null) {
            switch (recommendation.getDecision().toUpperCase()) {
                case "REROUTE":
                case "NOTIFY_CUSTOMER":
                case "INVESTIGATE":
                    this.status = ShipmentStatus.ACTION_TAKEN;
                    break;
                case "CLOSE":
                case "RESOLVED":
                    this.status = ShipmentStatus.CLOSED;
                    break;
                default:
                    if (this.status == ShipmentStatus.CREATED) {
                        this.status = ShipmentStatus.ANALYZED;
                    }
            }
        }
    }
    
    /**
     * Add an agent-specific decision to the snapshots
     * 
     * @param agent the name of the agent
     * @param recommendation the agent's recommendation
     */
    public void addAgentDecision(String agent, Recommendation recommendation) {
        if (agent == null || agent.trim().isEmpty()) {
            throw new IllegalArgumentException("Agent name cannot be null or empty");
        }
        if (recommendation == null) {
            throw new IllegalArgumentException("Recommendation cannot be null");
        }
        
        this.agentSnapshots.put(agent, recommendation);
        this.updatedAt = LocalDateTime.now();
    }
    
    /**
     * Shipment status enumeration
     */
    public enum ShipmentStatus {
        CREATED,
        DELAY_DETECTED,
        ANALYZED,
        ACTION_TAKEN,
        CLOSED
    }
}
