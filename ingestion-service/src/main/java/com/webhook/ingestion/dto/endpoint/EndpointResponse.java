package com.webhook.ingestion.dto.endpoint;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@Builder
public class EndpointResponse {

    private UUID id;
    private String url;
    private List<String> eventTypes;
    private String signingSecret;
    private boolean active;
}