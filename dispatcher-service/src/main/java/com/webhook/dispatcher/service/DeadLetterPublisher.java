
package com.webhook.dispatcher.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.webhook.dispatcher.dto.dlq.DeadLetterMessage;
import com.webhook.dispatcher.entity.Delivery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeadLetterPublisher {

    private static final String TOPIC = "webhook-deliveries-dlq";

    private final KafkaTemplate<String, byte[]> deadLetterKafkaTemplate;

    // Dedicated ObjectMapper with Java time support
    private final ObjectMapper objectMapper =
            new ObjectMapper().registerModule(new JavaTimeModule());

    public void publish(Delivery delivery) {

        try {
            DeadLetterMessage message = DeadLetterMessage.builder()
                    .deliveryId(delivery.getId())
                    .eventId(delivery.getEventId())
                    .endpointId(delivery.getEndpointId())
                    .endpointUrl(delivery.getEndpointUrl())
                    .eventType(delivery.getEventType())
                    .payload(delivery.getPayload())
                    .attempts(delivery.getAttempts())
                    .lastError(delivery.getLastError())
                    .failedAt(delivery.getLastAttemptAt())
                    .build();

            byte[] messageBytes = objectMapper.writeValueAsBytes(message);

            deadLetterKafkaTemplate.send(
                    TOPIC,
                    delivery.getId().toString(),
                    messageBytes
            ).get(10, TimeUnit.SECONDS);

            log.info("Delivery published to DLQ: {}", delivery.getId());

        } catch (Exception exception) {
            log.error("DLQ publication failed for delivery: {}",
                    delivery.getId(), exception);

            throw new IllegalStateException(
                    "Failed to publish delivery to DLQ", exception
            );
        }
    }
}
