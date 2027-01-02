package com.webhook.dispatcher.dto.delivery;

import com.webhook.dispatcher.entity.Delivery;
import com.webhook.dispatcher.entity.DeliveryStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class DeliveryResponse {

    private UUID id;
    private UUID eventId;
    private UUID endpointId;

    private String endpointUrl;
    private String eventType;
    private String payload;

    private DeliveryStatus status;
    private int attempts;

    private Integer responseStatus;
    private String responseBody;
    private String lastError;

    private LocalDateTime lastAttemptAt;
    private LocalDateTime nextAttemptAt;
    private LocalDateTime createdAt;

    private boolean dlqPublished;

    public static DeliveryResponse from(Delivery delivery) {
        return DeliveryResponse.builder()
                .id(delivery.getId())
                .eventId(delivery.getEventId())
                .endpointId(delivery.getEndpointId())
                .endpointUrl(delivery.getEndpointUrl())
                .eventType(delivery.getEventType())
                .payload(delivery.getPayload())
                .status(delivery.getStatus())
                .attempts(delivery.getAttempts())
                .responseStatus(delivery.getResponseStatus())
                .responseBody(delivery.getResponseBody())
                .lastError(delivery.getLastError())
                .lastAttemptAt(delivery.getLastAttemptAt())
                .nextAttemptAt(delivery.getNextAttemptAt())
                .createdAt(delivery.getCreatedAt())
                .dlqPublished(delivery.isDlqPublished())
                .build();
    }
}