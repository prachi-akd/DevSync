package com.secureapi.scanner.experiment;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.engine.ScanEngine;
import com.secureapi.scanner.engine.ScanSetupException;
import com.secureapi.scanner.engine.ScenarioSwitcher;
import com.secureapi.scanner.experiment.dto.ExperimentScenario;
import com.secureapi.scanner.scan.Scan;
import com.secureapi.scanner.scan.ScanMode;
import com.secureapi.scanner.scan.ScanRepository;
import com.secureapi.scanner.scan.ScanStatus;
import com.secureapi.scanner.target.Target;
import com.secureapi.scanner.target.TargetRepository;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

/**
 * Runs an experiment on the scan executor: for each scenario, switch the target, run a comparative
 * scan to completion, then aggregate. Scenarios run strictly one after another because they share
 * the target's state.
 */
@Component
public class ExperimentRunner {

	private static final Logger log = LoggerFactory.getLogger(ExperimentRunner.class);

	private final ExperimentRepository experiments;
	private final ScanRepository scans;
	private final TargetRepository targets;
	private final ScanEngine engine;
	private final ScenarioSwitcher switcher;
	private final ExperimentAggregator aggregator;
	private final ExperimentState state;

	public ExperimentRunner(ExperimentRepository experiments, ScanRepository scans, TargetRepository targets,
			ScanEngine engine, ScenarioSwitcher switcher, ExperimentAggregator aggregator, ExperimentState state) {
		this.experiments = experiments;
		this.scans = scans;
		this.targets = targets;
		this.engine = engine;
		this.switcher = switcher;
		this.aggregator = aggregator;
		this.state = state;
	}

	public void run(Long experimentId) {
		if (!state.start(experimentId)) {
			return;
		}
		Experiment experiment = experiments.findById(experimentId).orElseThrow();
		ScanStatus status = ScanStatus.COMPLETED;
		String error = null;
		List<Scan> created = new ArrayList<>();
		try {
			Target target = targets.findById(experiment.getTargetId())
					.orElseThrow(() -> new ScanSetupException("Target no longer exists"));
			List<ExperimentScenario> scenarios = Json.MAPPER.readValue(experiment.getScenariosJson(),
					new TypeReference<List<ExperimentScenario>>() {
					});
			for (int i = 0; i < scenarios.size(); i++) {
				if (state.isCancelled(experimentId)) {
					status = ScanStatus.CANCELLED;
					break;
				}
				ExperimentScenario scenario = scenarios.get(i);
				state.update(experimentId, 100 * i / scenarios.size(),
						"Scenario " + (i + 1) + "/" + scenarios.size() + ": " + scenario.label());
				Scan scan = new Scan(experiment.getOwnerUserId(), target.getId(),
						experiment.getName() + " – " + scenario.label(), ScanMode.COMPARATIVE, experiment.getOptionsJson());
				scan.setExperimentId(experimentId);
				scan.setScenarioLabel(scenario.label());
				scan = scans.save(scan);
				created.add(scan);
				switcher.apply(target, Json.write(scenario.payload()));
				ScanStatus scanStatus = engine.execute(scan.getId());
				if (scanStatus == ScanStatus.CANCELLED) {
					status = ScanStatus.CANCELLED;
					break;
				}
				if (scanStatus != ScanStatus.COMPLETED) {
					status = ScanStatus.PARTIAL;
				}
			}
			if (experiment.getRestoreScenarioJson() != null) {
				switcher.apply(target, experiment.getRestoreScenarioJson());
			}
		}
		catch (ScanSetupException ex) {
			status = ScanStatus.FAILED;
			error = ex.getMessage();
		}
		catch (RuntimeException ex) {
			status = ScanStatus.FAILED;
			error = "Unexpected error: " + ex.getClass().getSimpleName();
			log.error("Experiment {} failed", experimentId, ex);
		}
		List<Scan> finished = created.stream().map(s -> scans.findById(s.getId()).orElse(s)).toList();
		for (Scan s : finished) {
			if (s.getStatus() == ScanStatus.QUEUED) {
				s.setStatus(ScanStatus.CANCELLED);
				scans.save(s);
			}
		}
		state.finish(experimentId, status, error, Json.write(aggregator.aggregate(finished)));
	}
}
