package com.webhook.dispatcher.dto.event;

import lombok.*;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookEventMessage {

    private UUID eventId;

    private String tenantId;

    private String eventType;

    private String payload;

    private List<WebhookTarget> targets;
}