package com.webhook.ingestion.dto.endpoint;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;

@Data
public class EndpointRequest {

    @NotBlank
    @Pattern(regexp = "^https?://.+", message = "Enter a valid HTTP or HTTPS URL")
    private String url;

    @NotEmpty
    private List<@NotBlank String> eventTypes;
}