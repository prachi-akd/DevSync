package com.secureapi.scanner.experiment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

/**
 * @param payload body sent to the target's scenario endpoint, e.g.
 * {@code {"preset":"VULNERABLE_READ","denialStyle":"FORBIDDEN"}}
 */
public record ExperimentScenario(@NotBlank @Size(max = 120) String label,
		@NotNull @Schema(description = "Scenario body for the target's scenario endpoint") JsonNode payload) {
}
