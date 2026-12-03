package com.secureapi.scanner.evaluation;

import com.secureapi.scanner.finding.Finding;
import com.secureapi.scanner.finding.GroundTruthClassification;
import com.secureapi.scanner.spec.EndpointAction;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Compares a run's findings with the ground truth. Multiple findings for the same key (e.g. the
 * integer and UUID form of one object) count once. Findings outside the ground-truth universe are
 * false positives.
 */
@Component
public class GroundTruthEvaluator {

	private static final int MAX_LISTED_KEYS = 200;

	public EvaluationResult evaluate(GroundTruth gt, List<Finding> findings, Efficiency efficiency) {
		Set<EvaluationKey> predicted = new LinkedHashSet<>();
		findings.forEach(f -> predicted.add(keyOf(f)));

		Map<EndpointAction, int[]> counts = new LinkedHashMap<>();
		List<String> fnKeys = new ArrayList<>();
		List<String> fpKeys = new ArrayList<>();
		int vulnerableTotal = 0;

		for (Map.Entry<EvaluationKey, Boolean> e : gt.entries().entrySet()) {
			int[] c = counts.computeIfAbsent(e.getKey().action(), a -> new int[4]);
			boolean actual = e.getValue();
			boolean reported = predicted.contains(e.getKey());
			if (actual) {
				vulnerableTotal++;
			}
			if (actual && reported) {
				c[0]++;
			}
			else if (!actual && reported) {
				c[1]++;
				addCapped(fpKeys, e.getKey());
			}
			else if (actual) {
				c[2]++;
				addCapped(fnKeys, e.getKey());
			}
			else {
				c[3]++;
			}
		}
		for (EvaluationKey key : predicted) {
			if (!gt.contains(key)) {
				counts.computeIfAbsent(key.action(), a -> new int[4])[1]++;
				addCapped(fpKeys, key);
			}
		}

		Map<String, ConfusionMatrix> perAction = new LinkedHashMap<>();
		ConfusionMatrix overall = ConfusionMatrix.empty();
		for (EndpointAction action : EndpointAction.values()) {
			int[] c = counts.get(action);
			if (c != null) {
				ConfusionMatrix m = ConfusionMatrix.of(c[0], c[1], c[2], c[3]);
				perAction.put(action.name(), m);
				overall = overall.plus(m);
			}
		}
		Efficiency withRatio = new Efficiency(efficiency.candidateTests(), efficiency.prunedTests(),
				efficiency.executedTests(), efficiency.discoveryRequests(), efficiency.testRequests(),
				efficiency.verificationRequests(), efficiency.scannerRequests(), efficiency.controlRequests(),
				efficiency.durationMs(), overall.truePositives() == 0 ? null
						: Math.round(100.0 * efficiency.scannerRequests() / overall.truePositives()) / 100.0);
		return new EvaluationResult(true, gt.scenario(), overall, perAction, withRatio, vulnerableTotal,
				gt.entries().size(), fnKeys, fpKeys);
	}

	public static EvaluationResult unavailable(Efficiency efficiency) {
		return new EvaluationResult(false, null, null, Map.of(), efficiency, 0, 0, List.of(), List.of());
	}

	public GroundTruthClassification classify(GroundTruth gt, Finding finding) {
		return gt.isVulnerable(keyOf(finding)) ? GroundTruthClassification.TRUE_POSITIVE
				: GroundTruthClassification.FALSE_POSITIVE;
	}

	public static EvaluationKey keyOf(Finding f) {
		return EvaluationKey.of(f.getAttackerUsername(), f.getObjectId(), f.getAction());
	}

	private static void addCapped(List<String> list, EvaluationKey key) {
		if (list.size() < MAX_LISTED_KEYS) {
			list.add(key.toString());
		}
	}
}
