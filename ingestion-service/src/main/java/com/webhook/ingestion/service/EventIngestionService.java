package com.webhook.ingestion.service;

import com.webhook.ingestion.dto.event.EventIngestionResult;
import com.webhook.ingestion.dto.event.EventRequest;
import com.webhook.ingestion.dto.event.WebhookEventMessage;
import com.webhook.ingestion.dto.event.WebhookTarget;
import com.webhook.ingestion.entity.Event;
import com.webhook.ingestion.entity.Tenant;
import com.webhook.ingestion.repository.EventRepository;
import com.webhook.ingestion.repository.EventSubscriptionRepository;
import com.webhook.ingestion.repository.TenantRepository;
import com.webhook.ingestion.repository.WebhookEndpointRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventIngestionService {

    private final EventRepository eventRepository;
    private final TenantRepository tenantRepository;
    private final WebhookEndpointRepository endpointRepository;
    private final EventSubscriptionRepository subscriptionRepository;
    private final WebhookEventProducer webhookEventProducer;

    private final RedisRateLimiter rateLimiter;
    private final RedisIdempotencyService idempotencyService;

    @Transactional
    public EventIngestionResult ingestEvent(
            EventRequest request,
            String idempotencyKey
    ) {

        Tenant tenant = tenantRepository.findById(request.getTenantId())
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        String existingEventId = idempotencyService.reserveOrGet(
                tenant.getId(),
                idempotencyKey
        );

        if (existingEventId != null) {
            return new EventIngestionResult(
                    UUID.fromString(existingEventId),
                    true
            );
        }

        try {

            rateLimiter.checkLimit(tenant.getId());

            Event event = Event.builder()
                    .tenant(tenant)
                    .eventType(request.getEventType())
                    .payload(request.getPayload())
                    .build();

            Event savedEvent = eventRepository.save(event);

            List<WebhookTarget> targets = endpointRepository
                    .findByTenantIdAndActiveTrue(tenant.getId())
                    .stream()
                    .filter(endpoint -> subscriptionRepository
                            .findByEndpointId(endpoint.getId())
                            .stream()
                            .anyMatch(subscription ->
                                    subscription.getEventType()
                                            .equals(request.getEventType())))
                    .map(endpoint -> WebhookTarget.builder()
                            .endpointId(endpoint.getId())
                            .endpointUrl(endpoint.getUrl())
                            .signingSecret(endpoint.getSigningSecret())
                            .build())
                    .toList();

            WebhookEventMessage message = WebhookEventMessage.builder()
                    .eventId(savedEvent.getId())
                    .tenantId(tenant.getId().toString())
                    .eventType(request.getEventType())
                    .payload(request.getPayload())
                    .targets(targets)
                    .build();

            if (!targets.isEmpty()) {
                webhookEventProducer.publishEvent(message);
            }

            UUID eventId = savedEvent.getId();

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {

                        @Override
                        public void afterCommit() {
                            idempotencyService.markCompleted(
                                    tenant.getId(),
                                    idempotencyKey,
                                    eventId
                            );
                        }

                        @Override
                        public void afterCompletion(int status) {
                            if (status != STATUS_COMMITTED) {
                                idempotencyService.release(
                                        tenant.getId(),
                                        idempotencyKey
                                );
                            }
                        }
                    }
            );

            return new EventIngestionResult(eventId, false);

        } catch (RuntimeException exception) {

            idempotencyService.release(
                    tenant.getId(),
                    idempotencyKey
            );

            throw exception;
        }
    }
}