package com.secureapi.scanner.spec.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SpecContentRequest(@NotBlank @Size(max = 5_242_880) String content, @Size(max = 300) String sourceName) {
}
