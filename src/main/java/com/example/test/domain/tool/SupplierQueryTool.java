package com.example.test.domain.tool;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

/**
 * Tool for querying supplier information
 * In production, this would query a real supplier database
 */
@Slf4j
@Component
public class SupplierQueryTool implements Tool {
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Override
    public String getName() {
        return "query_supplier";
    }
    
    @Override
    public String getDescription() {
        return "Query supplier database for performance metrics, availability, and delivery times. Returns supplier ratings and capabilities.";
    }
    
    @Override
    public String getParameterSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "supplierId": {
                      "type": "string",
                      "description": "Optional specific supplier ID to query"
                    },
                    "productCategory": {
                      "type": "string",
                      "description": "Product category to find suppliers for"
                    },
                    "region": {
                      "type": "string",
                      "description": "Geographic region (e.g., 'NORTH_AMERICA', 'EUROPE', 'ASIA')"
                    }
                  }
                }
                """;
    }
    
    @Override
    public ToolResult execute(String parameters) {
        try {
            log.info("Executing supplier query with parameters: [{}]", parameters);
            
            // Validate JSON before parsing
            if (parameters == null || parameters.trim().isEmpty()) {
                parameters = "{}";
            }
            
            JsonNode params = objectMapper.readTree(parameters);
            String supplierId = params.has("supplierId") ? params.get("supplierId").asText() : null;
            String region = params.has("region") ? params.get("region").asText() : "NORTH_AMERICA";
            
            String result = simulateSupplierQuery(supplierId, region);
            
            return ToolResult.success(result);
            
        } catch (Exception e) {
            log.error("Supplier query failed", e);
            return ToolResult.failure("Failed to query supplier: " + e.getMessage());
        }
    }
    
    private String simulateSupplierQuery(String supplierId, String region) {
        // In production, query real supplier database
        
        if (supplierId != null) {
            return String.format("""
                    Supplier Details - %s:
                    - Performance Rating: 4.2/5.0
                    - On-Time Delivery: 87%%
                    - Quality Score: 92%%
                    - Average Lead Time: 5-7 days
                    - Current Capacity: 75%% utilized
                    - Accepts Rush Orders: Yes (+30%% fee)
                    - Last Delivery Issue: 15 days ago (minor delay)
                    - Contract Terms: Net 30, volume discounts available
                    """, supplierId);
        } else {
            return String.format("""
                    Available Suppliers in %s:
                    
                    1. Supplier A (Primary):
                       - Rating: 4.5/5.0, On-Time: 92%%, Lead: 5 days
                       - Status: Available, capacity at 65%%
                    
                    2. Supplier B (Backup):
                       - Rating: 4.0/5.0, On-Time: 85%%, Lead: 7 days
                       - Status: Available, capacity at 80%%
                    
                    3. Supplier C (Alternative):
                       - Rating: 3.8/5.0, On-Time: 80%%, Lead: 10 days
                       - Status: Available, lower cost option
                    
                    Recommendation: Supplier A for reliability, Supplier C for cost savings
                    """, region);
        }
    }
}
