package com.example.test.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Recommendation response with correlation ID for tracking")
public class RecommendationResponse {
    @Schema(description = "Recommended action to take", example = "REROUTE")
    private String decision;
    
    @Schema(description = "Detailed explanation for the recommendation", 
            example = "Delay of 18 hours exceeds threshold. Rerouting recommended.")
    private String reason;
    
    @Schema(description = "Confidence score (0.0 to 1.0)", example = "0.85", minimum = "0.0", maximum = "1.0")
    private Double confidence;
    
    @Schema(description = "Source agent that made the decision", example = "ROUTING")
    private String sourceAgent;
    
    @Schema(description = "Correlation ID for request tracking", example = "550e8400-e29b-41d4-a716-446655440000")
    private String correlationId;
}
