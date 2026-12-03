package com.secureapi.scanner.spec.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SpecFetchRequest(
		@Schema(description = "Absolute http(s) URL, or a path relative to the target base URL (e.g. /v3/api-docs)")
		@NotBlank @Size(max = 500) @Pattern(regexp = "(https?://|/)[^\\s]*", message = "must be an http(s) URL or start with /") String url) {
}
