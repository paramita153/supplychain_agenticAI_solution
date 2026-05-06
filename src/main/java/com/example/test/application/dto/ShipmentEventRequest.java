package com.example.test.application.dto;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request DTO for shipment delay analysis (legacy endpoint)")
public class ShipmentEventRequest {
    @NotBlank(message = "Shipment ID is required")
    @Schema(description = "Unique identifier for the shipment", example = "SHP-12345", required = true)
    private String shipmentId;
    
    @Schema(description = "Unique identifier for this delay event (auto-generated if not provided)", 
            example = "EVT-789012")
    private String eventId;
    
    @NotNull(message = "Delay hours is required")
    @Min(value = 0, message = "Delay hours must be non-negative")
    @Schema(description = "Number of hours the shipment is delayed", 
            example = "18", 
            required = true, 
            minimum = "0")
    private Integer delayHours;
    
    @NotBlank(message = "Origin is required")
    @Schema(description = "Origin location", example = "New York", required = true)
    private String origin;
    
    @NotBlank(message = "Destination is required")
    @Schema(description = "Destination location", example = "Los Angeles", required = true)
    private String destination;
    
    @NotBlank(message = "Product is required")
    @Schema(description = "Product being shipped", example = "Electronics", required = true)
    private String product;
    
    @Schema(description = "Timestamp when the delay occurred (auto-generated if not provided)", 
            example = "2026-05-06T10:30:00")
    private LocalDateTime timestamp;
}
