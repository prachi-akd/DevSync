package com.secureapi.scanner.experiment.dto;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.experiment.Experiment;
import com.secureapi.scanner.scan.ScanOptions;
import com.secureapi.scanner.scan.ScanStatus;
import java.time.Instant;
import java.util.List;
import tools.jackson.core.type.TypeReference;

public record ExperimentResponse(Long id, Long targetId, String targetName, String name, ScanStatus status,
		int progress, String phase, String errorMessage, ScanOptions options, List<ExperimentScenario> scenarios,
		ExperimentAggregate results, Instant createdAt, Instant startedAt, Instant finishedAt) {

	public static ExperimentResponse from(Experiment e, String targetName, ExperimentAggregate liveResults) {
		ExperimentAggregate results = e.getAggregateJson() != null
				? Json.MAPPER.readValue(e.getAggregateJson(), ExperimentAggregate.class) : liveResults;
		return new ExperimentResponse(e.getId(), e.getTargetId(), targetName, e.getName(), e.getStatus(),
				e.getProgress(), e.getPhase(), e.getErrorMessage(),
				Json.MAPPER.readValue(e.getOptionsJson(), ScanOptions.class),
				Json.MAPPER.readValue(e.getScenariosJson(), new TypeReference<List<ExperimentScenario>>() {
				}), results, e.getCreatedAt(), e.getStartedAt(), e.getFinishedAt());
	}
}
