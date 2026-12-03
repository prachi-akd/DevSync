package com.secureapi.scanner.experiment;

import com.secureapi.scanner.evaluation.ConfusionMatrix;
import com.secureapi.scanner.evaluation.EvaluationResult;
import com.secureapi.scanner.evaluation.RunEvaluationService;
import com.secureapi.scanner.experiment.dto.ExperimentAggregate;
import com.secureapi.scanner.experiment.dto.ExperimentAggregate.ApproachTotals;
import com.secureapi.scanner.experiment.dto.ExperimentAggregate.RunMetrics;
import com.secureapi.scanner.experiment.dto.ExperimentAggregate.ScenarioResult;
import com.secureapi.scanner.scan.Scan;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.scan.ScanRun;
import com.secureapi.scanner.scan.ScanRunRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class ExperimentAggregator {

	private final ScanRunRepository runs;

	public ExperimentAggregator(ScanRunRepository runs) {
		this.runs = runs;
	}

	public ExperimentAggregate aggregate(List<Scan> scans) {
		List<ScenarioResult> rows = new ArrayList<>();
		for (Scan scan : scans) {
			List<ScanRun> scanRuns = runs.findAllByScanIdOrderByIdAsc(scan.getId());
			RunMetrics baseline = metrics(scanRuns, ScanApproach.BASELINE);
			RunMetrics aware = metrics(scanRuns, ScanApproach.OWNERSHIP_AWARE);
			String scenario = scanRuns.stream().map(RunEvaluationService::read).filter(Objects::nonNull)
					.map(EvaluationResult::scenario).filter(Objects::nonNull).findFirst().orElse(null);
			rows.add(new ScenarioResult(scan.getScenarioLabel(), scan.getId(), scan.getStatus(), scenario, baseline,
					aware));
		}
		Map<String, ApproachTotals> totals = new LinkedHashMap<>();
		totals.put(ScanApproach.BASELINE.name(), totals(rows.stream().map(ScenarioResult::baseline).toList()));
		totals.put(ScanApproach.OWNERSHIP_AWARE.name(),
				totals(rows.stream().map(ScenarioResult::ownershipAware).toList()));
		return new ExperimentAggregate(rows, totals);
	}

	private static RunMetrics metrics(List<ScanRun> scanRuns, ScanApproach approach) {
		return scanRuns.stream().filter(r -> r.getApproach() == approach).findFirst().map(r -> {
			EvaluationResult result = RunEvaluationService.read(r);
			return new RunMetrics(r.getId(), r.getStatus(), result == null ? null : result.overall(),
					r.getCandidateTests(), r.getPrunedTests(), r.getExecutedTests(), r.getTestRequests(),
					r.getScannerRequests(), r.getDurationMs());
		}).orElse(null);
	}

	private static ApproachTotals totals(List<RunMetrics> list) {
		ConfusionMatrix micro = ConfusionMatrix.empty();
		List<Double> precisions = new ArrayList<>();
		List<Double> recalls = new ArrayList<>();
		List<Double> f1s = new ArrayList<>();
		int count = 0;
		int testRequests = 0;
		int scannerRequests = 0;
		int pruned = 0;
		long duration = 0;
		for (RunMetrics m : list) {
			if (m == null) {
				continue;
			}
			count++;
			testRequests += m.testRequests();
			scannerRequests += m.scannerRequests();
			pruned += m.prunedTests();
			duration += m.durationMs();
			if (m.metrics() != null) {
				micro = micro.plus(m.metrics());
				add(precisions, m.metrics().precision());
				add(recalls, m.metrics().recall());
				add(f1s, m.metrics().f1());
			}
		}
		return new ApproachTotals(count, micro, mean(precisions), mean(recalls), mean(f1s), testRequests,
				scannerRequests, pruned, duration);
	}

	private static void add(List<Double> list, Double value) {
		if (value != null) {
			list.add(value);
		}
	}

	private static Double mean(List<Double> values) {
		return values.isEmpty() ? null
				: Math.round(values.stream().mapToDouble(Double::doubleValue).average().orElse(0) * 10000.0) / 10000.0;
	}
}
