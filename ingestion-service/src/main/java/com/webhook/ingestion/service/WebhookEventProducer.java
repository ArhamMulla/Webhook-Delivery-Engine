package com.webhook.ingestion.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.webhook.ingestion.dto.event.WebhookEventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookEventProducer {

    private static final String TOPIC = "webhook-events";

    private final KafkaTemplate<String, byte[]> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publishEvent(WebhookEventMessage message) {
        try {
            byte[] eventBytes = objectMapper.writeValueAsBytes(message);

            kafkaTemplate.send(
                    TOPIC,
                    message.getEventId().toString(),
                    eventBytes
            );

            log.info("Event published to Kafka: {}", message.getEventId());

        } catch (Exception exception) {
            log.error("Failed to publish event to Kafka", exception);
            throw new RuntimeException("Failed to publish event", exception);
        }
    }
}