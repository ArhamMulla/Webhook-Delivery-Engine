package com.webhook.ingestion.repository;

import com.webhook.ingestion.entity.EventSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EventSubscriptionRepository
        extends JpaRepository<EventSubscription, UUID> {

    List<EventSubscription> findByEndpointId(UUID endpointId);

    List<EventSubscription> findByEventType(String eventType);

    void deleteByEndpointId(UUID endpointId);
}
