package com.secureapi.scanner.scan.dto;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.scan.Scan;
import com.secureapi.scanner.scan.ScanMode;
import com.secureapi.scanner.scan.ScanOptions;
import com.secureapi.scanner.scan.ScanStatus;
import java.time.Instant;
import java.util.List;

public record ScanResponse(Long id, Long targetId, String targetName, String name, ScanMode mode, ScanStatus status,
		int progress, String phase, String scenarioLabel, Long experimentId, String errorMessage, ScanOptions options,
		Instant createdAt, Instant startedAt, Instant finishedAt, List<RunSummary> runs) {

	public static ScanResponse from(Scan s, String targetName, List<RunSummary> runs) {
		return new ScanResponse(s.getId(), s.getTargetId(), targetName, s.getName(), s.getMode(), s.getStatus(),
				s.getProgress(), s.getPhase(), s.getScenarioLabel(), s.getExperimentId(), s.getErrorMessage(),
				Json.MAPPER.readValue(s.getOptionsJson(), ScanOptions.class), s.getCreatedAt(), s.getStartedAt(),
				s.getFinishedAt(), runs);
	}
}
