# Project Structure

```
test/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/example/test/
│   │   │       ├── TestApplication.java                    # Main Spring Boot application
│   │   │       ├── domain/                                 # Domain Layer
│   │   │       │   ├── model/                              # Domain entities
│   │   │       │   │   ├── ShipmentEvent.java             # Shipment delay event
│   │   │       │   │   ├── Recommendation.java            # AI recommendation entity
│   │   │       │   │   ├── DelayCase.java                 # Historical delay case
│   │   │       │   │   └── ShipmentState.java             # Shipment state tracking
│   │   │       │   ├── agent/                              # AI Agent implementations
│   │   │       │   │   ├── RoutingAgent.java              # Logistics routing agent (ReAct-enabled)
│   │   │       │   │   ├── SupplierAgent.java             # Supplier management agent (ReAct-enabled)
│   │   │       │   │   ├── InventoryAgent.java            # Inventory allocation agent (ReAct-enabled)
│   │   │       │   │   ├── OrchestratorAgent.java         # Multi-agent orchestrator
│   │   │       │   │   ├── react/                          # ReAct reasoning engine
│   │   │       │   │   │   ├── ReActExecutor.java        # ReAct loop controller
│   │   │       │   │   │   ├── AgentStep.java            # Single reasoning step
│   │   │       │   │   │   └── ReActResult.java          # Reasoning chain result
│   │   │       │   │   └── memory/                         # Agent memory system
│   │   │       │   │       ├── AgentMemory.java          # Memory storage
│   │   │       │   │       ├── MemoryService.java        # Memory management
│   │   │       │   │       ├── MemoryEntry.java          # Single memory item
│   │   │       │   │       └── MemoryType.java           # SHORT_TERM | LONG_TERM
│   │   │       │   ├── tool/                               # Tool system for agents
│   │   │       │   │   ├── Tool.java                      # Tool interface
│   │   │       │   │   ├── ToolResult.java                # Tool execution result
│   │   │       │   │   ├── ToolRegistry.java              # Tool discovery & management
│   │   │       │   │   ├── InventoryCheckTool.java        # Check inventory levels
│   │   │       │   │   ├── SupplierQueryTool.java         # Query supplier data
│   │   │       │   │   ├── RouteAnalysisTool.java         # Analyze shipping routes
│   │   │       │   │   └── WeatherCheckTool.java          # Check weather conditions
│   │   │       │   └── service/                            # Domain services
│   │   │       │       ├── DecisionEngine.java            # Weighted decision merger
│   │   │       │       └── RuleEngine.java                # Fallback rule-based logic
│   │   │       ├── application/                            # Application Layer
│   │   │       │   ├── service/                            # Application services
│   │   │       │   │   ├── AgentOrchestrationService.java # Main orchestration service
│   │   │       │   │   └── StateService.java              # State management service
│   │   │       │   └── dto/                                # Data Transfer Objects
│   │   │       │       ├── ShipmentEventRequest.java      # REST API request DTO
│   │   │       │       ├── RecommendationResponse.java    # REST API response DTO
│   │   │       │       └── ErrorResponse.java             # Error response DTO
│   │   │       └── infrastructure/                         # Infrastructure Layer
│   │   │           ├── rest/                               # REST API
│   │   │           │   ├── RecommendationController.java  # Main AI recommendation API
│   │   │           │   ├── ShipmentController.java        # Legacy shipment API
│   │   │           │   └── GlobalExceptionHandler.java    # Global exception handling
│   │   │           ├── llm/                                # LLM integration
│   │   │           │   ├── LLMClient.java                 # LLM client interface
│   │   │           │   ├── DeterministicLLMClient.java    # Mock LLM (Jackson JSON generation)
│   │   │           │   ├── OpenAILLMClient.java           # OpenAI GPT integration
│   │   │           │   └── PromptBuilder.java             # Specialized prompt builder
│   │   │           ├── rag/                                # RAG pipeline
│   │   │           │   ├── RAGPipeline.java               # Context generation pipeline
│   │   │           │   ├── RAGService.java                # Context retrieval service
│   │   │           │   ├── VectorStoreClient.java         # Vector store interface
│   │   │           │   └── InMemoryVectorStore.java       # In-memory vector store
│   │   │           ├── repository/                         # Data persistence
│   │   │           │   └── ShipmentStateRepository.java   # State repository
│   │   │           ├── kafka/                              # Kafka integration (optional)
│   │   │           │   └── ShipmentDelayConsumer.java     # Event consumer
│   │   │           └── config/                             # Configuration
│   │   │               ├── OpenApiConfig.java             # Swagger/OpenAPI config
│   │   │               ├── LLMConfigInfo.java             # LLM mode logger
│   │   │               ├── KafkaConsumerConfig.java       # Kafka setup
│   │   │               └── WebConfig.java                 # Web/CORS config
│   │   └── resources/
│   │       ├── application.properties                      # Application config
│   │       ├── static/                                     # Static resources
│   │       └── templates/                                  # Templates
│   └── test/
│       └── java/
│           └── com/example/test/
│               └── TestApplicationTests.java               # Test class
├── pom.xml                                                 # Maven dependencies
├── README.md                                               # Complete project documentation
├── HELP.md                                                 # Quick start guide
├── QUICKSTART.md                                           # Detailed usage guide
├── PROJECT_STRUCTURE.md                                    # This file
├── AGENTIC_AI_GUIDE.md                                     # Agentic AI architecture guide
└── test-agentic.sh                                         # Test script for agentic mode
```

## Layer Responsibilities

### Domain Layer
- **Pure business logic and domain entities**
- **Model**: Core entities (ShipmentEvent, Recommendation, DelayCase, ShipmentState)
- **Agent**: Specialized AI agents (Routing, Supplier, Inventory, Orchestrator)
- **Service**: Business rules (DecisionEngine for weighted merging, RuleEngine for fallback)
- No dependencies on frameworks or external libraries

### Application Layer
- **Coordinates domain objects and use cases**
- **Service**: Orchestration workflows (AgentOrchestrationService, StateService)
- **DTO**: Request/response objects for API layer
- Translates between domain models and DTOs
- Implements application-level business logic

### Infrastructure Layer
- **Technical implementations and integrations**
- **REST API**: Controllers for external communication (RecommendationController, ShipmentController)
- **LLM**: Language model integration (LLMClient, PromptBuilder)
- **RAG**: Retrieval-Augmented Generation pipeline (RAGPipeline, VectorStore)
- **Repository**: Data persistence and state management
- **Config**: OpenAPI/Swagger, Kafka, CORS configuration
- Framework-specific implementations

## Key Components

### 🤖 Agentic AI System (ReAct Pattern)
- **RoutingAgent**: Multi-step reasoning with tool usage for logistics optimization
- **SupplierAgent**: ReAct-based supplier analysis and decision making
- **InventoryAgent**: Tool-augmented inventory allocation strategies
- **OrchestratorAgent**: Coordinates agents in Simple or Agentic mode
- **Dual-Mode Support**: Each agent has `analyze()` (simple) and `analyzeWithReAct()` (agentic) methods

### ReAct Execution Engine
- **ReActExecutor**: Implements THOUGHT → ACTION → OBSERVATION loop (max 10 iterations)
- **AgentStep**: Represents one reasoning step in the chain
- **ReActResult**: Complete reasoning chain with final answer
- **Pattern Parsing**: Extracts THOUGHT, ACTION, ACTION_INPUT, OBSERVATION, FINAL_ANSWER from LLM responses

### Tool System
- **Tool Interface**: Contract for agent capabilities
- **ToolRegistry**: Auto-discovers and manages all available tools
- **InventoryCheckTool**: Query inventory levels across warehouses
- **SupplierQueryTool**: Retrieve supplier performance metrics
- **RouteAnalysisTool**: Analyze shipping routes and alternatives
- **WeatherCheckTool**: Check weather conditions for routes
- **Extensible**: Add new tools by implementing Tool interface

### Agent Memory System
- **AgentMemory**: Stores context and learnings for each agent
- **MemoryService**: Manages memory across all agents
- **Short-Term Memory**: Current execution context (cleared after completion)
- **Long-Term Memory**: Persistent patterns and learnings
- **Learning**: Agents store successful decision patterns for future reference

### RAG Pipeline
- **RAGPipeline**: Generates context from historical data for LLM prompts
- **RAGService**: Retrieves similar cases and past decisions
- **VectorStore**: Stores and searches historical delay cases
- **PromptBuilder**: Creates specialized prompts (simple + ReAct formats)
- **Context Integration**: Injects RAG context into ReAct reasoning loops

### LLM Integration
- **LLMClient Interface**: Pluggable LLM implementations
- **DeterministicLLMClient**: Mock mode for development (default, no API key needed)
- **OpenAILLMClient**: Production mode with real GPT-4 integration (requires API key)
- **LLMConfigInfo**: Logs active LLM mode at startup
- **Configuration-Driven**: Switch modes via `llm.openai.enabled` property
- **ReAct Support**: PromptBuilder includes ReAct-formatted prompts with tool descriptions

### Decision Logic
- **DecisionEngine**: Merges agent recommendations using weighted scoring (40% Routing, 35% Supplier, 25% Inventory)
- **RuleEngine**: Provides deterministic fallback when AI agents fail
- **StateService**: Manages shipment state and decision history

### APIs
- **POST /api/recommendation**: Main AI recommendation endpoint
- **POST /api/v1/shipments/delays/analyze**: Legacy endpoint with correlation tracking
- **Swagger UI**: Interactive API documentation at http://localhost:8081/swagger-ui.html
