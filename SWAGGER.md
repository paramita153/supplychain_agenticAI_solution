# Swagger/OpenAPI Documentation

## Overview
This Spring Boot application now includes **Swagger UI** for interactive API testing and documentation.

## Accessing Swagger UI

Once the application is running, you can access Swagger UI at:

**🌐 Swagger UI:** http://localhost:8081/swagger-ui.html

Alternative URLs that also work:
- http://localhost:8081/swagger-ui/index.html
- http://localhost:8081/swagger-ui/

## OpenAPI Specification

The raw OpenAPI 3.0 JSON specification is available at:

**📄 OpenAPI JSON:** http://localhost:8081/v3/api-docs

**📄 OpenAPI YAML:** http://localhost:8081/v3/api-docs.yaml

## Available API Endpoints

### 1. AI Recommendation Endpoint (Recommended)
**POST** `/api/recommendation`

The main endpoint for getting AI-powered recommendations.

**Example Request:**
```json
{
  "shipmentId": "SHP-123456",
  "eventId": "EVT-789012",
  "delayHours": 15,
  "origin": "New York",
  "destination": "Los Angeles",
  "product": "Electronics",
  "timestamp": "2026-05-06T10:30:00"
}
```

**Example Response:**
```json
{
  "decision": "REROUTE",
  "reason": "Delay of 15 hours exceeds 10-hour threshold. Rerouting through alternative logistics path recommended.",
  "confidence": 0.85,
  "sourceAgent": "ROUTING"
}
```

### 2. Shipment Delay Analysis (Legacy)
**POST** `/api/v1/shipments/delays/analyze`

Legacy endpoint with correlation ID support.

**Headers:**
- `X-Correlation-Id` (optional): For request tracking

### 3. Health Check
**GET** `/api/v1/shipments/health`

Simple health check endpoint.

## How to Use Swagger UI

1. **Start the Application:**
   ```bash
   ./mvnw spring-boot:run
   ```

2. **Open Swagger UI:**
   Navigate to http://localhost:8081/swagger-ui.html in your browser

3. **Test the API:**
   - Click on any endpoint to expand it
   - Click "Try it out" button
   - Fill in the request body with example data
   - Click "Execute" to send the request
   - View the response below

4. **Example Test Flow:**
   - Expand "AI Recommendation" section
   - Click on `POST /api/recommendation`
   - Click "Try it out"
   - Use this JSON:
     ```json
     {
       "shipmentId": "SHP-001",
       "eventId": "EVT-001",
       "delayHours": 20,
       "origin": "Chicago",
       "destination": "Miami",
       "product": "Medical Supplies",
       "timestamp": "2026-05-06T14:00:00"
     }
     ```
   - Click "Execute"
   - Observe the AI recommendation response

## API Features

### Multi-Agent AI System
The API uses three specialized AI agents running in parallel:
- **Routing Agent (40% weight)**: Logistics optimization
- **Supplier Agent (35% weight)**: Procurement decisions
- **Inventory Agent (25% weight)**: Stock management

### Robust JSON Handling
- **Jackson ObjectMapper**: All JSON responses generated with type-safe library
- **Brace-Matching Parser**: Handles malformed responses gracefully
- **Debug Tracing**: Comprehensive logging for troubleshooting

### RAG Pipeline
Retrieval-Augmented Generation with:
- Similar historical case retrieval
- Past decision history
- Context-aware recommendations

### Fallback Mechanisms
- Rule Engine fallback if LLM agents fail
- Deterministic logic for reliability

## Decision Types

The API can return the following decision types:
- `REROUTE`: Change logistics path
- `SUPPLIER_SWITCH`: Switch to alternative supplier
- `NOTIFY_CUSTOMER`: Proactive customer communication
- `EXPEDITE`: Use faster shipping method
- `MONITOR`: Continue monitoring
- `HOLD`: Wait for better conditions

## Configuration

Swagger is automatically enabled. To customize, modify:
- [OpenApiConfig.java](src/main/java/com/example/test/infrastructure/config/OpenApiConfig.java)

## Dependencies

Added to `pom.xml`:
```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.7.0</version>
</dependency>
```

## Troubleshooting

### Swagger UI Not Loading
1. Ensure application is running on port 8081
2. Check logs for startup errors
3. Try clearing browser cache
4. Access alternative URL: http://localhost:8081/swagger-ui/

### API Returns 400 Error
- Check that all required fields are provided
- Ensure `delayHours` is a positive integer
- Verify timestamp format: `YYYY-MM-DDTHH:mm:ss`

### API Returns 500 Error
- System falls back to RuleEngine automatically
- Check application logs for details
- Ensure all dependencies are properly loaded

## Online Testing

To test the API online (without local setup):
1. Deploy the application to a cloud platform (Heroku, AWS, Azure, etc.)
2. Update the server URL in [OpenApiConfig.java](src/main/java/com/example/test/infrastructure/config/OpenApiConfig.java)
3. Access Swagger UI at your deployed URL + `/swagger-ui.html`

## Additional Resources

- **Spring Boot Version**: 4.0.6
- **OpenAPI Version**: 3.0
- **Springdoc Version**: 2.7.0
- **Server Port**: 8081
