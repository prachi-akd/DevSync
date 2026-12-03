package com.secureapi.scanner.scan.dto;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.evaluation.EvaluationResult;
import com.secureapi.scanner.evaluation.RunEvaluationService;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.scan.ScanRun;
import com.secureapi.scanner.scan.ScanStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;

public record RunSummary(Long id, ScanApproach approach, ScanStatus status, int candidateTests, int prunedTests,
		int generatedTests, int executedTests, int vulnerableTests, int inconclusiveTests, int errorTests,
		long findingCount, int discoveryRequests, int testRequests, int verificationRequests, int scannerRequests,
		int controlRequests, long durationMs, EvaluationResult metrics, JsonNode ownershipSummary, List<String> notes,
		Instant startedAt, Instant finishedAt) {

	public static RunSummary from(ScanRun r, long findingCount) {
		List<String> notes = new ArrayList<>();
		JsonNode notesNode = Json.read(r.getNotes());
		if (notesNode != null) {
			notesNode.forEach(n -> notes.add(n.asString()));
		}
		return new RunSummary(r.getId(), r.getApproach(), r.getStatus(), r.getCandidateTests(), r.getPrunedTests(),
				r.getGeneratedTests(), r.getExecutedTests(), r.getVulnerableTests(), r.getInconclusiveTests(),
				r.getErrorTests(), findingCount, r.getDiscoveryRequests(), r.getTestRequests(),
				r.getVerificationRequests(), r.getScannerRequests(), r.getControlRequests(), r.getDurationMs(),
				RunEvaluationService.read(r), Json.read(r.getOwnershipSummaryJson()), notes, r.getStartedAt(),
				r.getFinishedAt());
	}
}
