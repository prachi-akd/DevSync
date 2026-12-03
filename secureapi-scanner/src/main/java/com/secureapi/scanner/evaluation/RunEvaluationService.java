package com.secureapi.scanner.evaluation;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.engine.RequestLedger;
import com.secureapi.scanner.finding.Finding;
import com.secureapi.scanner.finding.FindingRepository;
import com.secureapi.scanner.scan.ScanRun;
import com.secureapi.scanner.spec.EndpointAction;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

/** Computes and stores a run's metrics and labels each of its findings against the ground truth. */
@Service
public class RunEvaluationService {

	private final GroundTruthEvaluator evaluator;
	private final FindingRepository findings;

	public RunEvaluationService(GroundTruthEvaluator evaluator, FindingRepository findings) {
		this.evaluator = evaluator;
		this.findings = findings;
	}

	/**
	 * @param groundTruth the target's ground-truth document captured before the run, or {@code null}
	 * @param usernames the scan's test-account usernames (the evaluation universe's users)
	 * @param actions the actions the scan could test (the universe's operations)
	 */
	public EvaluationResult evaluate(ScanRun run, JsonNode groundTruth, Set<String> usernames,
			Set<EndpointAction> actions, RequestLedger.Snapshot requests) {
		Efficiency efficiency = new Efficiency(run.getCandidateTests(), run.getPrunedTests(), run.getExecutedTests(),
				requests.discovery(), requests.test(), requests.verification(), requests.scannerTotal(),
				requests.control(), run.getDurationMs(), null);
		List<Finding> runFindings = findings.findAllByRunIdOrderByIdAsc(run.getId());
		EvaluationResult result;
		if (groundTruth == null) {
			result = GroundTruthEvaluator.unavailable(efficiency);
		}
		else {
			GroundTruth gt = GroundTruth.parse(groundTruth, usernames, actions);
			result = evaluator.evaluate(gt, runFindings, efficiency);
			runFindings.forEach(f -> f.setGroundTruth(evaluator.classify(gt, f)));
			findings.saveAll(runFindings);
		}
		run.setMetricsJson(Json.write(result));
		return result;
	}

	public static EvaluationResult read(ScanRun run) {
		return run.getMetricsJson() == null ? null : Json.MAPPER.readValue(run.getMetricsJson(), EvaluationResult.class);
	}
}
