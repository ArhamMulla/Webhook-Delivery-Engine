package com.webhook.ingestion.service;

import com.webhook.ingestion.dto.event.WebhookEventMessage;
import com.webhook.ingestion.dto.event.WebhookTarget;
import com.webhook.ingestion.dto.event.EventRequest;
import com.webhook.ingestion.entity.Event;
import com.webhook.ingestion.entity.Tenant;
import com.webhook.ingestion.entity.WebhookEndpoint;
import com.webhook.ingestion.repository.EventRepository;
import com.webhook.ingestion.repository.TenantRepository;
import com.webhook.ingestion.repository.WebhookEndpointRepository;
import com.webhook.ingestion.repository.EventSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EventIngestionService {

    private final EventRepository eventRepository;
    private final TenantRepository tenantRepository;
    private final WebhookEndpointRepository endpointRepository;
    private final EventSubscriptionRepository subscriptionRepository;
    private final WebhookEventProducer webhookEventProducer;

    @Transactional
    public void ingestEvent(EventRequest request) {

        Tenant tenant = tenantRepository.findById(request.getTenantId())
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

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
                                subscription.getEventType().equals(request.getEventType())))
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
    }
}