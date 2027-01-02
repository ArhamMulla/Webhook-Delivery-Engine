package com.webhook.dispatcher.dto.delivery;

import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class ReplayRequest {

    @Pattern(
            regexp = "^https?://.+$",
            message = "URL must start with http:// or https://"
    )
    private String endpointUrl;
}