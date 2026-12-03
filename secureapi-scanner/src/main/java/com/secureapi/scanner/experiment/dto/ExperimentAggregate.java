package com.secureapi.scanner.experiment.dto;

import com.secureapi.scanner.evaluation.ConfusionMatrix;
import com.secureapi.scanner.scan.ScanStatus;
import java.util.List;
import java.util.Map;

/**
 * Experiment results: one row per scenario and micro-averaged totals per approach (confusion
 * matrices summed over scenarios), plus macro averages of the per-scenario F1 scores.
 */
public record ExperimentAggregate(List<ScenarioResult> scenarios, Map<String, ApproachTotals> totals) {

	public record RunMetrics(Long runId, ScanStatus status, ConfusionMatrix metrics, int candidateTests,
			int prunedTests, int executedTests, int testRequests, int scannerRequests, long durationMs) {
	}

	public record ScenarioResult(String label, Long scanId, ScanStatus status, String scenario, RunMetrics baseline,
			RunMetrics ownershipAware) {
	}

	public record ApproachTotals(int scenarios, ConfusionMatrix micro, Double macroPrecision, Double macroRecall,
			Double macroF1, int testRequests, int scannerRequests, int prunedTests, long durationMs) {
	}
}
