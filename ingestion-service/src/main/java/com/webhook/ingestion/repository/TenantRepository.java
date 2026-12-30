package com.webhook.ingestion.repository;

import com.webhook.ingestion.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    Optional<Tenant> findByApiKey(String apiKey);

    boolean existsByName(String name);
}
