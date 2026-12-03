package com.secureapi.scanner.spec.dto;

import jakarta.validation.constraints.NotNull;

public record EndpointUpdateRequest(@NotNull Boolean excluded) {
}
