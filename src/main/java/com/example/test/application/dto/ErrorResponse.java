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
@Schema(description = "Error response for validation failures and server errors")
public class ErrorResponse {
    @Schema(description = "Error message describing what went wrong", 
            example = "An error occurred while processing the request")
    private String message;
    
    @Schema(description = "Error type or category (e.g., Bad Request, Internal Server Error)", 
            example = "Error")
    private String error;
    
    @Schema(description = "HTTP status code (400, 500, etc.)")
    private Integer status;
    
    @Schema(description = "Timestamp when the error occurred", 
            example = "2026-05-06T10:30:45.123")
    private String timestamp;
}
