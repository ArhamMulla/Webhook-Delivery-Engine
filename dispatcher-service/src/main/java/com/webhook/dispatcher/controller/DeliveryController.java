package com.webhook.dispatcher.controller;

import com.webhook.dispatcher.dto.delivery.DeliveryResponse;
import com.webhook.dispatcher.dto.delivery.ReplayRequest;
import com.webhook.dispatcher.service.DeliveryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/deliveries")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryService deliveryService;

    @GetMapping
    public List<DeliveryResponse> getAllDeliveries() {
        return deliveryService.getAllDeliveries();
    }

    @GetMapping("/{id}")
    public DeliveryResponse getDeliveryById(@PathVariable UUID id) {
        return deliveryService.getDeliveryById(id);
    }

    @PostMapping("/{id}/replay")
    public DeliveryResponse replayDelivery(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) ReplayRequest request) {

        return deliveryService.replayDelivery(id, request);
    }
}