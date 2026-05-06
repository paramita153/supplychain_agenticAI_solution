package com.example.test.infrastructure.rest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.test.application.dto.ErrorResponse;
import com.example.test.application.service.AgentOrchestrationService;
import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST Controller for AI Agent Recommendations
 * Provides endpoint for getting shipment delay recommendations
 */
@Slf4j
@RestController
@RequestMapping("/api/recommendation")
@Validated
@RequiredArgsConstructor
@Tag(name = "AI Recommendation", description = "Multi-agent AI recommendation system for shipment delays")
public class RecommendationController {

    private final AgentOrchestrationService agentOrchestrationService;

    /**
     * Get AI recommendation for shipment delay
     * 
     * POST /api/recommendation
     * 
     * @param event the shipment delay event
     * @return recommendation with decision, reason, and confidence
     */
    @Operation(
        summary = "Get AI-powered recommendation for shipment delay",
        description = "Analyzes shipment delay using multiple AI agents (Routing, Supplier, Inventory) with RAG pipeline. " +
                     "Returns weighted recommendation based on delay severity, historical cases, and past decisions."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successfully generated recommendation",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = Recommendation.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input - validation failed (missing required fields, invalid data types, constraint violations)",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(
                    value = "{\"message\":\"Validation failed for object='shipmentEvent'\",\"error\":\"Bad Request\",\"status\":400,\"timestamp\":\"2026-05-06T10:30:45.123\"}"
                )
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal server error - system automatically falls back to rule-based engine",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(
                    value = "{\"message\":\"An unexpected error occurred. Please try again later.\",\"error\":\"Internal Server Error\",\"status\":500,\"timestamp\":\"2026-05-06T10:30:45.123\"}"
                )
            )
        )
    })
    @PostMapping
    public ResponseEntity<Recommendation> getRecommendation(@Valid @RequestBody ShipmentEvent event) {
        log.info("Received recommendation request for shipment: {}", event.getShipmentId());

        // Generate event ID if not provided
        if (event.getEventId() == null || event.getEventId().isEmpty()) {
            event.setEventId("EVT-" + System.currentTimeMillis());
            log.debug("Generated event ID: {}", event.getEventId());
        }

        // Set timestamp if not provided
        if (event.getTimestamp() == null) {
            event.setTimestamp(java.time.LocalDateTime.now());
            log.debug("Set current timestamp: {}", event.getTimestamp());
        }

        // Get recommendation from orchestration service
        Recommendation recommendation = agentOrchestrationService.handle(event);

        log.info("Returning recommendation: decision={}, source={}, confidence={:.2f}",
                recommendation.getDecision(),
                recommendation.getSourceAgent(),
                recommendation.getConfidence());

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(recommendation);
    }
}
