package com.webhook.ingestion.service;

import com.webhook.ingestion.dto.endpoint.EndpointRequest;
import com.webhook.ingestion.dto.endpoint.EndpointResponse;
import com.webhook.ingestion.entity.EventSubscription;
import com.webhook.ingestion.entity.Tenant;
import com.webhook.ingestion.entity.WebhookEndpoint;
import com.webhook.ingestion.repository.EventSubscriptionRepository;
import com.webhook.ingestion.repository.TenantRepository;
import com.webhook.ingestion.repository.WebhookEndpointRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EndpointService {

    private final TenantRepository tenantRepository;
    private final WebhookEndpointRepository endpointRepository;
    private final EventSubscriptionRepository subscriptionRepository;

    @Transactional
    public EndpointResponse registerEndpoint(UUID tenantId, EndpointRequest request) {

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        String signingSecret = "whsec_" +
                UUID.randomUUID().toString().replace("-", "");

        WebhookEndpoint endpoint = WebhookEndpoint.builder()
                .url(request.getUrl())
                .signingSecret(signingSecret)
                .active(true)
                .tenant(tenant)
                .build();

        WebhookEndpoint savedEndpoint = endpointRepository.save(endpoint);

        List<EventSubscription> subscriptions = request.getEventTypes()
                .stream()
                .distinct()
                .map(eventType -> EventSubscription.builder()
                        .eventType(eventType)
                        .endpoint(savedEndpoint)
                        .build())
                .toList();

        subscriptionRepository.saveAll(subscriptions);

        return EndpointResponse.builder()
                .id(savedEndpoint.getId())
                .url(savedEndpoint.getUrl())
                .eventTypes(request.getEventTypes().stream().distinct().toList())
                .signingSecret(signingSecret)
                .active(savedEndpoint.isActive())
                .build();
    }
}