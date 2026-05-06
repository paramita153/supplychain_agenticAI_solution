package com.example.test.domain.model;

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
@Schema(description = "Shipment delay event containing all details about the delay")
public class ShipmentEvent {
    @NotBlank(message = "Shipment ID is required")
    @Schema(description = "Unique identifier for the shipment", example = "SHP-123456", required = true)
    private String shipmentId;
    
    @NotBlank(message = "Event ID is required")
    @Schema(description = "Unique identifier for this delay event", example = "EVT-789012", required = true)
    private String eventId;
    
    @NotNull(message = "Delay hours is required")
    @Min(value = 0, message = "Delay hours must be non-negative")
    @Schema(description = "Number of hours the shipment is delayed", example = "15", required = true, minimum = "0")
    private Integer delayHours;
    
    @NotBlank(message = "Origin is required")
    @Schema(description = "Origin location of the shipment", example = "New York", required = true)
    private String origin;
    
    @NotBlank(message = "Destination is required")
    @Schema(description = "Destination location of the shipment", example = "Los Angeles", required = true)
    private String destination;
    
    @NotBlank(message = "Product is required")
    @Schema(description = "Product being shipped", example = "Electronics", required = true)
    private String product;
    
    @NotNull(message = "Timestamp is required")
    @Schema(description = "Timestamp when the delay occurred", example = "2026-05-06T10:30:00", required = true)
    private LocalDateTime timestamp;
}
