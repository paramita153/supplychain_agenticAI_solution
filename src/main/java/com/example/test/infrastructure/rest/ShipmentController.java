package com.example.test.infrastructure.rest;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.test.application.dto.ErrorResponse;
import com.example.test.application.dto.RecommendationResponse;
import com.example.test.application.dto.ShipmentEventRequest;
import com.example.test.application.service.AgentOrchestrationService;
import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/v1/shipments")
@RequiredArgsConstructor
@Validated
@Tag(name = "Shipment Management", description = "Legacy API for shipment delay analysis")
public class ShipmentController {

    private final AgentOrchestrationService agentOrchestrationService;

    /**
     * Analyze a shipment delay and get recommendation
     * 
     * @param request shipment event details
     * @param correlationId optional correlation ID for tracking
     * @return recommendation response
     */
    @Operation(
        summary = "Analyze shipment delay",
        description = "Legacy endpoint for analyzing shipment delays. Use /api/recommendation for the latest API."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successfully analyzed delay",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = RecommendationResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid input - validation failed",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(
                    value = "{\"message\":\"Validation failed for object='shipmentEventRequest'\",\"error\":\"Bad Request\",\"status\":400,\"timestamp\":\"2026-05-06T10:30:45.123\"}"
                )
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal server error",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class),
                examples = @ExampleObject(
                    value = "{\"message\":\"An unexpected error occurred. Please try again later.\",\"error\":\"Internal Server Error\",\"status\":500,\"timestamp\":\"2026-05-06T10:30:45.123\"}"
                )
            )
        )
    })
    @PostMapping("/delays/analyze")
    public ResponseEntity<RecommendationResponse> analyzeDelay(
            @Valid @RequestBody ShipmentEventRequest request,
            @Parameter(description = "Correlation ID for request tracking", example = "550e8400-e29b-41d4-a716-446655440000")
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId) {
        
        if (correlationId == null || correlationId.isEmpty()) {
            correlationId = UUID.randomUUID().toString();
        }
        
        // Generate eventId and timestamp if not provided
        String eventId = request.getEventId() != null ? request.getEventId() : UUID.randomUUID().toString();
        LocalDateTime timestamp = request.getTimestamp() != null ? request.getTimestamp() : LocalDateTime.now();
        
        log.info("Received delay analysis request - correlationId: {}, shipmentId: {}, eventId: {}",
                correlationId, request.getShipmentId(), eventId);
        
        // Convert DTO to domain model
        ShipmentEvent event = ShipmentEvent.builder()
                .shipmentId(request.getShipmentId())
                .eventId(eventId)
                .delayHours(request.getDelayHours())
                .origin(request.getOrigin())
                .destination(request.getDestination())
                .product(request.getProduct())
                .timestamp(timestamp)
                .build();
        
        // Process through agent orchestration
        Recommendation recommendation = agentOrchestrationService.handle(event);
        
        // Convert to response DTO
        RecommendationResponse response = RecommendationResponse.builder()
                .decision(recommendation.getDecision())
                .reason(recommendation.getReason())
                .confidence(recommendation.getConfidence())
                .sourceAgent(recommendation.getSourceAgent())
                .correlationId(correlationId)
                .build();
        
        log.info("Returning recommendation - correlationId: {}, decision: {}, confidence: {}",
                correlationId, response.getDecision(), response.getConfidence());
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Health check endpoint
     */
    @Operation(
        summary = "Health check",
        description = "Simple health check endpoint to verify service availability"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Service is healthy"
    )
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}
