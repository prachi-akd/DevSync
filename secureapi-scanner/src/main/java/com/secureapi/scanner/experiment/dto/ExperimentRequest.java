package com.secureapi.scanner.experiment.dto;

import com.secureapi.scanner.scan.ScanOptions;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import tools.jackson.databind.JsonNode;

public record ExperimentRequest(@NotNull Long targetId, @Size(max = 120) String name,
		@NotEmpty @Size(max = 40) List<@Valid ExperimentScenario> scenarios, @Valid ScanOptions options,
		@Schema(description = "Scenario applied after the experiment (optional)") JsonNode restoreScenario) {
}
