package com.secureapi.scanner.scan.dto;

import com.secureapi.scanner.evaluation.ConfusionMatrix;
import com.secureapi.scanner.evaluation.EvaluationResult;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Baseline vs. ownership-aware results of one comparative scan.
 *
 * @param deltas ownership-aware minus baseline for the headline metrics (positive recall/precision
 * deltas and negative false-positive deltas favour the proposed approach)
 */
public record ComparisonResponse(Long scanId, String scenario, RunSummary baseline, RunSummary ownershipAware,
		Map<String, Number> deltas) {

	public static ComparisonResponse of(Long scanId, RunSummary baseline, RunSummary aware) {
		Map<String, Number> deltas = new LinkedHashMap<>();
		EvaluationResult b = baseline == null ? null : baseline.metrics();
		EvaluationResult a = aware == null ? null : aware.metrics();
		String scenario = a != null && a.scenario() != null ? a.scenario() : b != null ? b.scenario() : null;
		if (b != null && a != null && b.overall() != null && a.overall() != null) {
			ConfusionMatrix bm = b.overall();
			ConfusionMatrix am = a.overall();
			deltas.put("truePositives", am.truePositives() - bm.truePositives());
			deltas.put("falsePositives", am.falsePositives() - bm.falsePositives());
			deltas.put("falseNegatives", am.falseNegatives() - bm.falseNegatives());
			put(deltas, "precision", am.precision(), bm.precision());
			put(deltas, "recall", am.recall(), bm.recall());
			put(deltas, "f1", am.f1(), bm.f1());
			put(deltas, "falsePositiveRate", am.falsePositiveRate(), bm.falsePositiveRate());
		}
		if (baseline != null && aware != null) {
			deltas.put("scannerRequests", aware.scannerRequests() - baseline.scannerRequests());
			deltas.put("testRequests", aware.testRequests() - baseline.testRequests());
		}
		return new ComparisonResponse(scanId, scenario, baseline, aware, deltas);
	}

	private static void put(Map<String, Number> deltas, String key, Double aware, Double baseline) {
		if (aware != null && baseline != null) {
			deltas.put(key, Math.round((aware - baseline) * 10000.0) / 10000.0);
		}
	}
}
