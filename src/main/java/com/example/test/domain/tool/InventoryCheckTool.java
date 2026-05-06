package com.example.test.domain.tool;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

/**
 * Tool for checking inventory levels
 * In production, this would query a real inventory system
 */
@Slf4j
@Component
public class InventoryCheckTool implements Tool {
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Override
    public String getName() {
        return "check_inventory";
    }
    
    @Override
    public String getDescription() {
        return "Check inventory levels for a specific product at warehouses. Returns available quantities and locations.";
    }
    
    @Override
    public String getParameterSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "productId": {
                      "type": "string",
                      "description": "The product ID to check inventory for"
                    },
                    "location": {
                      "type": "string",
                      "description": "Optional warehouse location (e.g., 'US-EAST', 'US-WEST', 'EU')"
                    }
                  },
                  "required": ["productId"]
                }
                """;
    }
    
    @Override
    public ToolResult execute(String parameters) {
        try {
            log.info("Executing inventory check with parameters: [{}]", parameters);
            
            // Validate JSON before parsing
            if (parameters == null || parameters.trim().isEmpty()) {
                parameters = "{}";
            }
            
            JsonNode params = objectMapper.readTree(parameters);
            String productId = params.has("productId") ? params.get("productId").asText() : "UNKNOWN_PRODUCT";
            String location = params.has("location") ? params.get("location").asText() : "ALL";
            
            // Simulate inventory lookup
            String result = simulateInventoryCheck(productId, location);
            
            return ToolResult.success(result);
            
        } catch (Exception e) {
            log.error("Inventory check failed", e);
            return ToolResult.failure("Failed to check inventory: " + e.getMessage());
        }
    }
    
    private String simulateInventoryCheck(String productId, String location) {
        // In production, query real inventory database
        // For now, return simulated data
        
        if ("ALL".equals(location)) {
            return String.format("""
                    Inventory Status for Product %s:
                    - Warehouse US-EAST: 450 units (Normal stock)
                    - Warehouse US-WEST: 120 units (Low stock)
                    - Warehouse EU: 850 units (High stock)
                    - Warehouse ASIA: 300 units (Normal stock)
                    Total Available: 1720 units
                    Replenishment ETA: US-WEST in 3 days
                    """, productId);
        } else {
            int quantity = (int) (Math.random() * 1000);
            String status = quantity > 500 ? "High stock" : quantity > 200 ? "Normal stock" : "Low stock";
            return String.format("""
                    Inventory Status for Product %s at %s:
                    - Available Quantity: %d units
                    - Status: %s
                    - Reorder Point: 150 units
                    - Lead Time: 5-7 days
                    """, productId, location, quantity, status);
        }
    }
}
