package com.example.test.application.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.example.test.domain.model.ShipmentState;
import com.example.test.domain.model.ShipmentState.ShipmentStatus;
import com.example.test.infrastructure.repository.ShipmentStateRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class StateService {

    private final ShipmentStateRepository repository;

    /**
     * Get existing shipment state or create a new one if not found
     * 
     * @param shipmentId the shipment ID
     * @return existing or newly created ShipmentState
     */
    public ShipmentState getOrCreate(String shipmentId) {
        if (shipmentId == null || shipmentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Shipment ID cannot be null or empty");
        }

        return repository.findByShipmentId(shipmentId)
                .orElseGet(() -> {
                    log.info("Creating new shipment state for ID: {}", shipmentId);
                    ShipmentState newState = ShipmentState.builder()
                            .shipmentId(shipmentId)
                            .status(ShipmentStatus.CREATED)
                            .updatedAt(LocalDateTime.now())
                            .build();
                    return repository.save(newState);
                });
    }

    /**
     * Check if an event has already been processed for this shipment
     * 
     * @param state the shipment state to check
     * @param eventId the event ID to check
     * @return true if the event was already processed, false otherwise
     */
    public boolean isDuplicateEvent(ShipmentState state, String eventId) {
        if (state == null) {
            throw new IllegalArgumentException("ShipmentState cannot be null");
        }
        if (eventId == null || eventId.trim().isEmpty()) {
            log.warn("Event ID is null or empty for shipment: {}", state.getShipmentId());
            return false;
        }

        boolean isDuplicate = eventId.equals(state.getLastProcessedEventId());
        
        if (isDuplicate) {
            log.warn("Duplicate event detected - shipmentId: {}, eventId: {}", 
                    state.getShipmentId(), eventId);
        }
        
        return isDuplicate;
    }

    /**
     * Save the shipment state to the repository
     * 
     * @param state the shipment state to save
     * @return the saved shipment state
     */
    public ShipmentState save(ShipmentState state) {
        if (state == null) {
            throw new IllegalArgumentException("ShipmentState cannot be null");
        }

        state.setUpdatedAt(LocalDateTime.now());
        ShipmentState savedState = repository.save(state);
        
        log.info("Saved shipment state - shipmentId: {}, status: {}, lastEventId: {}", 
                savedState.getShipmentId(), 
                savedState.getStatus(), 
                savedState.getLastProcessedEventId());
        
        return savedState;
    }
}
