package com.example.test.infrastructure.kafka;

import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import com.example.test.application.service.AgentOrchestrationService;
import com.example.test.domain.model.Recommendation;
import com.example.test.domain.model.ShipmentEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "spring.kafka.enabled", havingValue = "true", matchIfMissing = false)
public class ShipmentDelayConsumer {

    private final AgentOrchestrationService agentOrchestrationService;

    @KafkaListener(
            topics = "shipment-delay",
            groupId = "${spring.kafka.consumer.group-id:shipment-delay-consumer}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeShipmentDelay(
            @Payload ShipmentEvent event,
            @Header(value = KafkaHeaders.CORRELATION_ID, required = false) String correlationId) {
        
        // Generate correlationId if not present
        if (correlationId == null || correlationId.isEmpty()) {
            correlationId = UUID.randomUUID().toString();
        }

        log.info("Received shipment delay event - correlationId: {}, shipmentId: {}, delayHours: {}",
                correlationId, event.getShipmentId(), event.getDelayHours());

        try {
            // Process event through agent orchestration service
            Recommendation recommendation = agentOrchestrationService.handle(event);

            // Log final recommendation
            log.info("Final recommendation - correlationId: {}, shipmentId: {}, decision: {}, reason: {}, confidence: {}, sourceAgent: {}",
                    correlationId,
                    event.getShipmentId(),
                    recommendation.getDecision(),
                    recommendation.getReason(),
                    recommendation.getConfidence(),
                    recommendation.getSourceAgent());

        } catch (Exception e) {
            log.error("Error processing shipment delay event - correlationId: {}, shipmentId: {}, error: {}",
                    correlationId, event.getShipmentId(), e.getMessage(), e);
        }
    }
}
