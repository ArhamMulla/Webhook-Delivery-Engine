package com.webhook.dispatcher.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.webhook.dispatcher.dto.event.WebhookEventMessage;
import com.webhook.dispatcher.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class WebhookEventConsumer {

    private final DeliveryService deliveryService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "webhook-events")
    public void consume(byte[] message) throws Exception {

        WebhookEventMessage event =
                objectMapper.readValue(message, WebhookEventMessage.class);

        log.info("Received event: {}", event.getEventId());

        deliveryService.processEvent(event);
    }
}