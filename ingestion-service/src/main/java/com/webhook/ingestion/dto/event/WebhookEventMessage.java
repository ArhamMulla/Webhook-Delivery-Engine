package com.webhook.ingestion.dto.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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