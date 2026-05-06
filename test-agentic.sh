#!/bin/bash

# Test Agentic AI System
echo "=========================================="
echo "Testing Agentic AI Mode"
echo "=========================================="

# Test case: 15-hour delay
echo ""
echo "Test Case: 15-hour delay (should trigger REROUTE with tool usage)"
echo ""

curl -X POST http://localhost:8081/api/recommendation \
  -H "Content-Type: application/json" \
  -d '{
    "shipmentId": "SHP-AGT-001",
    "eventId": "EVT-TEST-001",
    "delayHours": 15,
    "origin": "New York",
    "destination": "Los Angeles",
    "product": "Electronics",
    "timestamp": "2026-05-06T10:00:00"
  }' | jq .

echo ""
echo "=========================================="
echo "Check application logs for ReAct reasoning chain"
echo "=========================================="
