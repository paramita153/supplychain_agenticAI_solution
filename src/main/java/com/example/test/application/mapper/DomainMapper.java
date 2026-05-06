package com.example.test.application.mapper;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.example.test.application.dto.RecommendationResponse;
import com.example.test.application.dto.ShipmentEventRequest;
import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;

@Component
public class DomainMapper {

    /**
     * Convert ShipmentEventRequest DTO to ShipmentEvent domain model
     */
    public ShipmentEvent toDomain(ShipmentEventRequest request) {
        return ShipmentEvent.builder()
                .shipmentId(request.getShipmentId())
                .eventId(request.getEventId() != null ? request.getEventId() : UUID.randomUUID().toString())
                .delayHours(request.getDelayHours())
                .origin(request.getOrigin())
                .destination(request.getDestination())
                .product(request.getProduct())
                .timestamp(request.getTimestamp() != null ? request.getTimestamp() : LocalDateTime.now())
                .build();
    }

    /**
     * Convert Recommendation domain model to RecommendationResponse DTO
     */
    public RecommendationResponse toResponse(Recommendation recommendation, String correlationId) {
        return RecommendationResponse.builder()
                .decision(recommendation.getDecision())
                .reason(recommendation.getReason())
                .confidence(recommendation.getConfidence())
                .sourceAgent(recommendation.getSourceAgent())
                .correlationId(correlationId)
                .build();
    }
}
