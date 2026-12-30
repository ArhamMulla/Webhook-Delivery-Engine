package com.webhook.ingestion.dto.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class EventRequest {

    @NotNull
    private UUID tenantId;

    @NotBlank
    private String eventType;

    @NotBlank
    private String payload;
}