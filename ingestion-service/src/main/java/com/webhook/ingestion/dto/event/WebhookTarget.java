package com.webhook.ingestion.dto.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookTarget {

    private UUID endpointId;

    private String endpointUrl;

    private String signingSecret;
}