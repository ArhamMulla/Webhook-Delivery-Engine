package com.webhook.dispatcher.service;

import com.webhook.dispatcher.dto.delivery.DeliveryResponse;
import com.webhook.dispatcher.dto.delivery.ReplayRequest;
import com.webhook.dispatcher.dto.event.WebhookEventMessage;
import com.webhook.dispatcher.dto.event.WebhookTarget;
import com.webhook.dispatcher.entity.Delivery;
import com.webhook.dispatcher.entity.DeliveryStatus;
import com.webhook.dispatcher.repository.DeliveryRepository;
import com.webhook.dispatcher.util.SecretEncryptionService;
import com.webhook.dispatcher.util.WebhookSignatureUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryService {

    private static final int MAX_ATTEMPTS = 6;
    private static final long INITIAL_DELAY_SECONDS = 5;

    private final DeliveryRepository deliveryRepository;
    private final WebClient webClient;
    private final SecretEncryptionService encryptionService;
    private final DeadLetterPublisher deadLetterPublisher;

    public void processEvent(WebhookEventMessage message) {

        for (WebhookTarget target : message.getTargets()) {

            Delivery delivery = Delivery.builder()
                    .eventId(message.getEventId())
                    .endpointId(target.getEndpointId())
                    .endpointUrl(target.getEndpointUrl())
                    .eventType(message.getEventType())
                    .payload(message.getPayload())
                    .encryptedSigningSecret(
                            encryptionService.encrypt(target.getSigningSecret())
                    )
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
        delivery.setNextAttemptAt(null);

        try {
            String signingSecret = encryptionService.decrypt(
                    delivery.getEncryptedSigningSecret()
            );

            String signature = WebhookSignatureUtil.generateSignature(
                    delivery.getPayload(),
                    signingSecret
            );

            ResponseEntity<String> response = webClient.post()
                    .uri(delivery.getEndpointUrl())
                    .header("Content-Type", "application/json")
                    .header("X-Webhook-Signature", signature)
                    .header("X-Webhook-Event", delivery.getEventType())
                    .bodyValue(delivery.getPayload())
                    .exchangeToMono(clientResponse ->
                            clientResponse.toEntity(String.class)
                    )
                    .block();

            if (response != null) {

                delivery.setResponseStatus(
                        response.getStatusCode().value()
                );

                delivery.setResponseBody(response.getBody());

                if (response.getStatusCode().is2xxSuccessful()) {
                    delivery.setStatus(DeliveryStatus.SUCCESS);
                    delivery.setLastError(null);

                    log.info("Webhook delivered successfully: {}",
                            delivery.getId());

                } else {
                    scheduleRetry(
                            delivery,
                            "HTTP error: " + response.getStatusCode().value()
                    );
                }
            }

        } catch (Exception exception) {
            scheduleRetry(delivery, exception.getMessage());

            log.error("Webhook delivery failed: {}",
                    delivery.getId(), exception);
        }

        deliveryRepository.save(delivery);
    }

    private void scheduleRetry(Delivery delivery, String error) {

        delivery.setLastError(error);

        if (delivery.getAttempts() >= MAX_ATTEMPTS) {

            delivery.setStatus(DeliveryStatus.FAILED);
            delivery.setNextAttemptAt(null);

            log.error("Maximum delivery attempts reached: {}",
                    delivery.getId());

        } else {

            long delay = INITIAL_DELAY_SECONDS
                    * (1L << (delivery.getAttempts() - 1));

            delivery.setStatus(DeliveryStatus.PENDING);
            delivery.setNextAttemptAt(
                    LocalDateTime.now().plusSeconds(delay)
            );

            log.info("Retry scheduled for delivery {} in {} seconds",
                    delivery.getId(), delay);
        }
    }

    @Scheduled(fixedDelay = 1000)
    public void retryPendingDeliveries() {

        List<Delivery> pendingDeliveries =
                deliveryRepository
                        .findByStatusAndNextAttemptAtLessThanEqualAndAttemptsLessThan(
                                DeliveryStatus.PENDING,
                                LocalDateTime.now(),
                                MAX_ATTEMPTS
                        );

        for (Delivery delivery : pendingDeliveries) {
            sendWebhook(delivery);
        }
    }

    @Scheduled(fixedDelay = 5000)
    public void publishFailedDeliveriesToDlq() {

        List<Delivery> failedDeliveries =
                deliveryRepository.findByStatusAndDlqPublishedFalse(
                        DeliveryStatus.FAILED
                );

        for (Delivery delivery : failedDeliveries) {

            try {
                deadLetterPublisher.publish(delivery);

                delivery.setDlqPublished(true);
                deliveryRepository.save(delivery);

            } catch (Exception exception) {

                log.error(
                        "Could not publish delivery {} to DLQ",
                        delivery.getId(),
                        exception
                );
            }
        }
    }

    public List<DeliveryResponse> getAllDeliveries() {

        return deliveryRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(DeliveryResponse::from)
                .collect(Collectors.toList());
    }


    public DeliveryResponse getDeliveryById(UUID id) {

        Delivery delivery = deliveryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Delivery not found: " + id
                ));

        return DeliveryResponse.from(delivery);
    }


    public DeliveryResponse replayDelivery(UUID id, ReplayRequest request) {

        Delivery original = deliveryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Delivery not found: " + id
                ));

        if (original.getStatus() != DeliveryStatus.FAILED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only failed deliveries can be replayed"
            );
        }

        String replayUrl = original.getEndpointUrl();

        if (request != null
                && request.getEndpointUrl() != null
                && !request.getEndpointUrl().isBlank()) {

            replayUrl = request.getEndpointUrl().trim();
        }

        Delivery replay = Delivery.builder()
                .eventId(original.getEventId())
                .endpointId(original.getEndpointId())
                .endpointUrl(replayUrl)
                .eventType(original.getEventType())
                .payload(original.getPayload())
                .encryptedSigningSecret(original.getEncryptedSigningSecret())
                .status(DeliveryStatus.PENDING)
                .attempts(0)
                .build();

        replay = deliveryRepository.save(replay);

        log.info("Replaying delivery {} as new delivery {}",
                original.getId(), replay.getId());

        sendWebhook(replay);

        return DeliveryResponse.from(
                deliveryRepository.findById(replay.getId())
                        .orElseThrow()
        );
    }
}