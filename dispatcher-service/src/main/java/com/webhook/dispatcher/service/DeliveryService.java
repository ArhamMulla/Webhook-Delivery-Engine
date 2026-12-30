package com.webhook.dispatcher.service;

import com.webhook.dispatcher.dto.event.WebhookEventMessage;
import com.webhook.dispatcher.dto.event.WebhookTarget;
import com.webhook.dispatcher.entity.Delivery;
import com.webhook.dispatcher.entity.DeliveryStatus;
import com.webhook.dispatcher.repository.DeliveryRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.http.HttpStatusCode;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final WebClient webClient;

    public void processEvent(WebhookEventMessage message) {

        for (WebhookTarget target : message.getTargets()) {

            Delivery delivery = Delivery.builder()
                    .eventId(message.getEventId())
                    .endpointId(target.getEndpointId())
                    .endpointUrl(target.getEndpointUrl())
                    .eventType(message.getEventType())
                    .payload(message.getPayload())
                    .status(DeliveryStatus.PENDING)
                    .attempts(0)
                    .build();

            delivery = deliveryRepository.save(delivery);

            sendWebhook(delivery);
        }
    }

    private void sendWebhook(Delivery delivery) {

        delivery.setAttempts(delivery.getAttempts() + 1);
        delivery.setLastAttemptAt(LocalDateTime.now());

        try {

            String responseBody = webClient.post()
                    .uri(delivery.getEndpointUrl())
                    .header("Content-Type", "application/json")
                    .bodyValue(delivery.getPayload())
                    .retrieve()
                    .onStatus(
                            HttpStatusCode::isError,
                            response -> response.bodyToMono(String.class)
                                    .defaultIfEmpty("HTTP error")
                                    .map(RuntimeException::new)
                    )
                    .bodyToMono(String.class)
                    .block();

            delivery.setStatus(DeliveryStatus.SUCCESS);
            delivery.setResponseBody(responseBody);

            log.info(
                    "Webhook delivered successfully: deliveryId={}",
                    delivery.getId()
            );

        } catch (Exception exception) {

            delivery.setStatus(DeliveryStatus.PENDING);
            delivery.setLastError(exception.getMessage());

            log.error(
                    "Webhook delivery failed: deliveryId={}",
                    delivery.getId()
            );
        }

        deliveryRepository.save(delivery);
    }
}