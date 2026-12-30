package com.webhook.ingestion.controller;

import com.webhook.ingestion.dto.endpoint.EndpointRequest;
import com.webhook.ingestion.dto.endpoint.EndpointResponse;
import com.webhook.ingestion.service.EndpointService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/endpoints")
@RequiredArgsConstructor
public class EndpointController {

    private final EndpointService endpointService;

    @PostMapping
    public ResponseEntity<EndpointResponse> registerEndpoint(
            @RequestParam UUID tenantId,
            @Valid @RequestBody EndpointRequest request) {

        EndpointResponse response =
                endpointService.registerEndpoint(tenantId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}