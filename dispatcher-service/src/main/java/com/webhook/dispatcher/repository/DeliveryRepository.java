package com.webhook.dispatcher.repository;

import com.webhook.dispatcher.entity.Delivery;
import com.webhook.dispatcher.entity.DeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DeliveryRepository
        extends JpaRepository<Delivery, UUID> {

    List<Delivery> findByEventId(UUID eventId);

    List<Delivery> findByEndpointId(UUID endpointId);

    List<Delivery> findByStatus(DeliveryStatus status);
}