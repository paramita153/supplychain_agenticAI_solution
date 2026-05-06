package com.example.test.infrastructure.llm;

import org.springframework.stereotype.Component;

import com.example.test.domain.model.ShipmentEvent;

import lombok.extern.slf4j.Slf4j;

/**
 * Builds specialized prompts for different agent types
 * Supports both simple JSON responses and ReAct-style agentic reasoning
 */
@Slf4j
@Component
public class PromptBuilder {

    /**
     * Build prompt for Routing Agent
     * Focuses on logistics path optimization and rerouting decisions
     */
    public String buildRoutingPrompt(ShipmentEvent event, String context) {
        log.debug("Building routing prompt for shipment: {}", event.getShipmentId());
        
        return String.format("""
                You are a Routing Agent specialized in logistics optimization and path planning.
                
                Your task: Analyze the shipment delay and determine the best routing decision.
                
                %s
                
                ROUTING CONSIDERATIONS:
                - Evaluate alternative routes and logistics paths
                - Consider transit time vs. cost tradeoffs
                - Assess carrier availability and reliability
                - Factor in weather, traffic, and infrastructure conditions
                
                DECISION OPTIONS:
                - REROUTE: Change to alternative logistics path
                - MONITOR: Continue on current route with monitoring
                - EXPEDITE: Use faster shipping method
                - HOLD: Wait for better conditions
                
                IMPORTANT: You MUST respond with valid JSON in exactly this format:
                {
                  "decision": "<one of the decision options above>",
                  "reason": "<detailed explanation of why this decision is optimal>",
                  "confidence": <number between 0.0 and 1.0>
                }
                
                Respond with ONLY the JSON, no additional text.
                """, context);
    }

    /**
     * Build prompt for Supplier Agent
     * Focuses on supplier management and procurement decisions
     */
    public String buildSupplierPrompt(ShipmentEvent event, String context) {
        log.debug("Building supplier prompt for shipment: {}", event.getShipmentId());
        
        return String.format("""
                You are a Supplier Agent specialized in procurement and supplier relationship management.
                
                Your task: Analyze the shipment delay and determine if supplier changes are needed.
                
                %s
                
                SUPPLIER CONSIDERATIONS:
                - Evaluate current supplier performance and reliability
                - Assess backup supplier availability and capacity
                - Consider supplier switching costs and lead times
                - Factor in quality, price, and delivery guarantees
                
                DECISION OPTIONS:
                - SUPPLIER_SWITCH: Switch to alternative supplier
                - SUPPLIER_ESCALATE: Escalate issue with current supplier
                - MONITOR: Continue with current supplier
                - NEGOTIATE: Renegotiate terms or expedite shipping
                
                IMPORTANT: You MUST respond with valid JSON in exactly this format:
                {
                  "decision": "<one of the decision options above>",
                  "reason": "<detailed explanation of why this decision is optimal>",
                  "confidence": <number between 0.0 and 1.0>
                }
                
                Respond with ONLY the JSON, no additional text.
                """, context);
    }

    /**
     * Build prompt for Inventory Agent
     * Focuses on inventory management and stock allocation decisions
     */
    public String buildInventoryPrompt(ShipmentEvent event, String context) {
        log.debug("Building inventory prompt for shipment: {}", event.getShipmentId());
        
        return String.format("""
                You are an Inventory Agent specialized in stock management and allocation.
                
                Your task: Analyze the shipment delay and determine inventory adjustment actions.
                
                %s
                
                INVENTORY CONSIDERATIONS:
                - Evaluate current stock levels and safety stock requirements
                - Assess alternative inventory sources and warehouses
                - Consider customer demand and order priority
                - Factor in storage costs and inventory carrying costs
                
                DECISION OPTIONS:
                - ALLOCATE_ALTERNATIVE: Use inventory from alternative location
                - BACKORDER: Place customer on backorder
                - SPLIT_SHIPMENT: Send partial fulfillment from available stock
                - MONITOR: Wait for original shipment
                
                IMPORTANT: You MUST respond with valid JSON in exactly this format:
                {
                  "decision": "<one of the decision options above>",
                  "reason": "<detailed explanation of why this decision is optimal>",
                  "confidence": <number between 0.0 and 1.0>
                }
                
                Respond with ONLY the JSON, no additional text.
                """, context);
    }

    /**
     * Build a general prompt for orchestration
     * Used when calling LLM without specific agent specialization
     */
    public String buildGeneralPrompt(ShipmentEvent event, String context) {
        log.debug("Building general prompt for shipment: {}", event.getShipmentId());
        
        return String.format("""
                You are a Logistics AI Agent analyzing shipment delays and making recommendations.
                
                Your task: Analyze the shipment delay and provide the best course of action.
                
                %s
                
                DECISION OPTIONS:
                - REROUTE: Change logistics path or carrier
                - SUPPLIER_SWITCH: Switch to alternative supplier
                - NOTIFY_CUSTOMER: Proactively communicate with customer
                - EXPEDITE: Use faster shipping method
                - MONITOR: Continue monitoring with no immediate action
                
                IMPORTANT: You MUST respond with valid JSON in exactly this format:
                {
                  "decision": "<one of the decision options above>",
                  "reason": "<detailed explanation of why this decision is optimal>",
                  "confidence": <number between 0.0 and 1.0>
                }
                
                Respond with ONLY the JSON, no additional text.
                """, context);
    }
    
    // ========== ReAct-Style Agentic Prompts ==========
    
    /**
     * Build ReAct-style prompt for Routing Agent with tool use
     */
    public String buildReActRoutingPrompt(ShipmentEvent event, String context, String toolDescriptions, String memory) {
        log.debug("Building ReAct routing prompt for shipment: {}", event.getShipmentId());
        
        return String.format("""
                You are a Routing Agent with advanced reasoning capabilities.
                You can use tools to gather information before making decisions.
                
                TASK: Analyze shipment delay and determine optimal routing decision.
                
                SHIPMENT DETAILS:
                %s
                
                HISTORICAL CONTEXT:
                %s
                
                AGENT MEMORY:
                %s
                
                AVAILABLE TOOLS:
                %s
                
                REASONING FORMAT:
                You must use the ReAct (Reasoning + Acting) pattern to solve this task.
                
                Follow this exact format:
                
                THOUGHT: [Your reasoning about what to do next]
                ACTION: [tool_name]
                ACTION_INPUT: {"parameter": "value"}
                
                After each action, you will receive:
                OBSERVATION: [Result from the tool]
                
                Then continue:
                THOUGHT: [Analyze the observation and plan next step]
                ACTION: [next_tool_name]
                ACTION_INPUT: {"parameter": "value"}
                
                When you have enough information to make a final decision:
                THOUGHT: [Final reasoning]
                FINAL_ANSWER: {
                  "decision": "REROUTE|MONITOR|EXPEDITE|HOLD",
                  "reason": "Detailed explanation with evidence from tool results",
                  "confidence": 0.0-1.0,
                  "evidence": ["fact1", "fact2", "fact3"]
                }
                
                EXAMPLE:
                THOUGHT: I need to check if weather is affecting the current route
                ACTION: check_weather
                ACTION_INPUT: {"location": "Chicago", "forecastDays": 3}
                OBSERVATION: Severe storm expected in Chicago for next 48 hours
                THOUGHT: Weather is problematic. Let me analyze alternative routes.
                ACTION: analyze_route
                ACTION_INPUT: {"origin": "New York", "destination": "Los Angeles", "currentRoute": "via Chicago"}
                OBSERVATION: Alternative route via Denver adds 1 day but avoids storm
                THOUGHT: I have enough evidence. Denver route is safer despite delay.
                FINAL_ANSWER: {"decision": "REROUTE", "reason": "Storm in Chicago makes current route risky. Denver route is 1 day slower but weather is clear.", "confidence": 0.85, "evidence": ["Severe storm in Chicago", "Denver route clear", "Only 1 day additional delay"]}
                
                Begin your reasoning now.
                """, formatEventDetails(event), context, memory, toolDescriptions);
    }
    
    /**
     * Build ReAct-style prompt for Supplier Agent with tool use
     */
    public String buildReActSupplierPrompt(ShipmentEvent event, String context, String toolDescriptions, String memory) {
        log.debug("Building ReAct supplier prompt for shipment: {}", event.getShipmentId());
        
        return String.format("""
                You are a Supplier Agent with advanced reasoning capabilities.
                You can use tools to gather information before making decisions.
                
                TASK: Analyze supplier performance and determine if supplier changes are needed.
                
                SHIPMENT DETAILS:
                %s
                
                HISTORICAL CONTEXT:
                %s
                
                AGENT MEMORY:
                %s
                
                AVAILABLE TOOLS:
                %s
                
                REASONING FORMAT:
                You must use the ReAct (Reasoning + Acting) pattern to solve this task.
                
                Follow this exact format:
                
                THOUGHT: [Your reasoning about what to do next]
                ACTION: [tool_name]
                ACTION_INPUT: {"parameter": "value"}
                
                After each action, you will receive:
                OBSERVATION: [Result from the tool]
                
                Then continue reasoning until you have enough information.
                
                When ready for final decision:
                THOUGHT: [Final reasoning]
                FINAL_ANSWER: {
                  "decision": "SUPPLIER_SWITCH|SUPPLIER_ESCALATE|MONITOR|NEGOTIATE",
                  "reason": "Detailed explanation with evidence from tool results",
                  "confidence": 0.0-1.0,
                  "evidence": ["fact1", "fact2", "fact3"]
                }
                
                EXAMPLE:
                THOUGHT: I need to check the current supplier's performance metrics
                ACTION: query_supplier
                ACTION_INPUT: {"supplierId": "SUPPLIER_A"}
                OBSERVATION: Performance rating 4.2/5.0, On-time delivery 87%%, recent delay 15 days ago
                THOUGHT: Performance is decent but not great. Let me check alternative suppliers.
                ACTION: query_supplier
                ACTION_INPUT: {"region": "NORTH_AMERICA"}
                OBSERVATION: Supplier B has 4.5 rating, 92%% on-time, 5-day lead time
                THOUGHT: Supplier B is clearly superior and available. Recommend switch.
                FINAL_ANSWER: {"decision": "SUPPLIER_SWITCH", "reason": "Supplier B offers better performance (92%% vs 87%% on-time) and faster delivery (5 days vs 7 days)", "confidence": 0.90, "evidence": ["Current supplier: 87%% on-time", "Supplier B: 92%% on-time, faster lead time", "Both have capacity"]}
                
                Begin your reasoning now.
                """, formatEventDetails(event), context, memory, toolDescriptions);
    }
    
    /**
     * Build ReAct-style prompt for Inventory Agent with tool use
     */
    public String buildReActInventoryPrompt(ShipmentEvent event, String context, String toolDescriptions, String memory) {
        log.debug("Building ReAct inventory prompt for shipment: {}", event.getShipmentId());
        
        return String.format("""
                You are an Inventory Agent with advanced reasoning capabilities.
                You can use tools to gather information before making decisions.
                
                TASK: Analyze inventory levels and determine optimal allocation strategy.
                
                SHIPMENT DETAILS:
                %s
                
                HISTORICAL CONTEXT:
                %s
                
                AGENT MEMORY:
                %s
                
                AVAILABLE TOOLS:
                %s
                
                REASONING FORMAT:
                You must use the ReAct (Reasoning + Acting) pattern to solve this task.
                
                Follow this exact format:
                
                THOUGHT: [Your reasoning about what to do next]
                ACTION: [tool_name]
                ACTION_INPUT: {"parameter": "value"}
                
                After each action, you will receive:
                OBSERVATION: [Result from the tool]
                
                Then continue reasoning until you have enough information.
                
                When ready for final decision:
                THOUGHT: [Final reasoning]
                FINAL_ANSWER: {
                  "decision": "ALLOCATE_ALTERNATIVE|BACKORDER|SPLIT_SHIPMENT|MONITOR",
                  "reason": "Detailed explanation with evidence from tool results",
                  "confidence": 0.0-1.0,
                  "evidence": ["fact1", "fact2", "fact3"]
                }
                
                EXAMPLE:
                THOUGHT: I need to check current inventory levels across all warehouses
                ACTION: check_inventory
                ACTION_INPUT: {"productId": "PROD_123", "location": "ALL"}
                OBSERVATION: US-EAST: 450 units, US-WEST: 120 units (low), EU: 850 units, Total: 1720 units
                THOUGHT: US-WEST is low stock but EU has plenty. Check if EU can ship to this destination.
                ACTION: analyze_route
                ACTION_INPUT: {"origin": "EU-Warehouse", "destination": "Customer-Location"}
                OBSERVATION: EU to customer: 7 days transit, $380 cost, available
                THOUGHT: EU can fulfill. It's 2 days slower but guarantees delivery.
                FINAL_ANSWER: {"decision": "ALLOCATE_ALTERNATIVE", "reason": "EU warehouse has 850 units available and can ship in 7 days. This avoids backorder and ensures fulfillment.", "confidence": 0.88, "evidence": ["EU has 850 units in stock", "7-day transit time acceptable", "Avoids customer disappointment"]}
                
                Begin your reasoning now.
                """, formatEventDetails(event), context, memory, toolDescriptions);
    }
    
    /**
     * Format event details for prompts
     */
    private String formatEventDetails(ShipmentEvent event) {
        return String.format("""
                Shipment ID: %s
                Event ID: %s
                Origin: %s
                Destination: %s
                Product: %s
                Delay Hours: %d
                Timestamp: %s
                """,
                event.getShipmentId(),
                event.getEventId(),
                event.getOrigin(),
                event.getDestination(),
                event.getProduct(),
                event.getDelayHours(),
                event.getTimestamp());
    }
}

