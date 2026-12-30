package com.webhook.ingestion.repository;

import com.webhook.ingestion.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EventRepository extends JpaRepository<Event, UUID> {

    List<Event> findByTenantId(UUID tenantId);

    List<Event> findByEventType(String eventType);
}
