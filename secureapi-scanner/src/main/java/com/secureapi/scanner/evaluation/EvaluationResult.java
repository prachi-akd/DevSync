package com.secureapi.scanner.evaluation;

import java.util.List;
import java.util.Map;

/**
 * @param groundTruthAvailable whether detection metrics could be computed at all
 * @param falseNegativeKeys missed vulnerabilities (capped list, for analysis)
 * @param falsePositiveKeys reported non-vulnerabilities (capped list, for analysis)
 */
public record EvaluationResult(boolean groundTruthAvailable, String scenario, ConfusionMatrix overall,
		Map<String, ConfusionMatrix> perAction, Efficiency efficiency, int groundTruthVulnerable, int universeSize,
		List<String> falseNegativeKeys, List<String> falsePositiveKeys) {
}
