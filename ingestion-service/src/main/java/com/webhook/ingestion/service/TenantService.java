package com.webhook.ingestion.service;

import com.webhook.ingestion.dto.tenant.TenantRequest;
import com.webhook.ingestion.dto.tenant.TenantResponse;
import com.webhook.ingestion.entity.Tenant;
import com.webhook.ingestion.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantService {

    private final TenantRepository tenantRepository;

    @Transactional
    public TenantResponse registerTenant(TenantRequest request) {

        if (tenantRepository.existsByName(request.getName())) {
            throw new IllegalArgumentException("Tenant name already exists");
        }

        String apiKey = "wh_" + UUID.randomUUID().toString().replace("-", "");

        Tenant tenant = Tenant.builder()
                .name(request.getName())
                .apiKey(apiKey)
                .build();

        Tenant savedTenant = tenantRepository.save(tenant);

        return TenantResponse.builder()
                .id(savedTenant.getId())
                .name(savedTenant.getName())
                .apiKey(savedTenant.getApiKey())
                .build();
    }
}