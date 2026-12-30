package com.webhook.ingestion.controller;

import com.webhook.ingestion.dto.tenant.TenantRequest;
import com.webhook.ingestion.dto.tenant.TenantResponse;
import com.webhook.ingestion.service.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @PostMapping
    public ResponseEntity<TenantResponse> registerTenant(
            @Valid @RequestBody TenantRequest request) {

        TenantResponse response = tenantService.registerTenant(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}