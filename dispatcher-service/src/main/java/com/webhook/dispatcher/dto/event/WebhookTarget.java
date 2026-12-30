package com.webhook.dispatcher.dto.event;

import lombok.*;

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