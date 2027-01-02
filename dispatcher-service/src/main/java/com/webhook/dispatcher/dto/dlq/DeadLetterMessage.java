package com.webhook.dispatcher.dto.dlq;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class DeadLetterMessage {

    private UUID deliveryId;
    private UUID eventId;
    private UUID endpointId;

    private String endpointUrl;
    private String eventType;
    private String payload;

    private int attempts;
    private String lastError;
    private LocalDateTime failedAt;
}