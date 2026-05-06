package com.example.test.infrastructure.repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

import com.example.test.domain.model.ShipmentState;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Repository
public class ShipmentStateRepository {

    private final Map<String, ShipmentState> storage = new ConcurrentHashMap<>();

    /**
     * Find a shipment state by shipment ID
     * 
     * @param shipmentId the shipment ID to search for
     * @return Optional containing the ShipmentState if found, empty otherwise
     */
    public Optional<ShipmentState> findByShipmentId(String shipmentId) {
        if (shipmentId == null || shipmentId.trim().isEmpty()) {
            log.warn("Attempted to find shipment with null or empty ID");
            return Optional.empty();
        }
        
        ShipmentState state = storage.get(shipmentId);
        log.debug("Finding shipment state for ID: {} - Found: {}", shipmentId, state != null);
        return Optional.ofNullable(state);
    }

    /**
     * Save or update a shipment state
     * 
     * @param shipmentState the shipment state to save
     * @return the saved shipment state
     */
    public ShipmentState save(ShipmentState shipmentState) {
        if (shipmentState == null) {
            throw new IllegalArgumentException("ShipmentState cannot be null");
        }
        if (shipmentState.getShipmentId() == null || shipmentState.getShipmentId().trim().isEmpty()) {
            throw new IllegalArgumentException("ShipmentState must have a valid shipmentId");
        }
        
        storage.put(shipmentState.getShipmentId(), shipmentState);
        log.info("Saved shipment state for ID: {} with status: {}", 
                shipmentState.getShipmentId(), shipmentState.getStatus());
        
        return shipmentState;
    }

    /**
     * Get the total count of stored shipment states (useful for monitoring)
     * 
     * @return count of shipments in storage
     */
    public long count() {
        return storage.size();
    }

    /**
     * Clear all stored shipment states (useful for testing)
     */
    public void clear() {
        log.warn("Clearing all shipment states from in-memory storage");
        storage.clear();
    }
}
