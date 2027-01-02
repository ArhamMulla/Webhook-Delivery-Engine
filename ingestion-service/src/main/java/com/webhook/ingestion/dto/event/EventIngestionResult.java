package com.webhook.ingestion.dto.event;

import java.util.UUID;

public record EventIngestionResult(
        UUID eventId,
        boolean duplicate
) {
}