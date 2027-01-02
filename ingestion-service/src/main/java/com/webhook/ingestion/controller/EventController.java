package com.webhook.ingestion.controller;

import com.webhook.ingestion.dto.event.EventIngestionResult;
import com.webhook.ingestion.dto.event.EventRequest;
import com.webhook.ingestion.service.EventIngestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
public class EventController {

    private final EventIngestionService eventIngestionService;

    @PostMapping
    public ResponseEntity<EventIngestionResult> ingestEvent(
            @Valid @RequestBody EventRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey
    ) {

        if (idempotencyKey.isBlank() || idempotencyKey.length() > 128) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key must contain 1 to 128 characters"
            );
        }

        EventIngestionResult result =
                eventIngestionService.ingestEvent(request, idempotencyKey);

        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(result);
    }
}