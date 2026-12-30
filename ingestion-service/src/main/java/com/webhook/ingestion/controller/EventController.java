package com.webhook.ingestion.controller;

import com.webhook.ingestion.dto.event.EventRequest;
import com.webhook.ingestion.service.EventIngestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
public class EventController {

    private final EventIngestionService eventIngestionService;

    @PostMapping
    public ResponseEntity<String> ingestEvent(
            @Valid @RequestBody EventRequest request) {

        eventIngestionService.ingestEvent(request);

        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body("Event accepted successfully");
    }
}