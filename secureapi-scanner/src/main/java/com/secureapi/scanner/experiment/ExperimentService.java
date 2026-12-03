package com.secureapi.scanner.experiment;

import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.config.AsyncConfig;
import com.secureapi.scanner.engine.ScanCancellation;
import com.secureapi.scanner.experiment.dto.ExperimentAggregate;
import com.secureapi.scanner.experiment.dto.ExperimentRequest;
import com.secureapi.scanner.experiment.dto.ExperimentResponse;
import com.secureapi.scanner.scan.ScanOptions;
import com.secureapi.scanner.scan.ScanRepository;
import com.secureapi.scanner.scan.ScanService;
import com.secureapi.scanner.scan.ScanStatus;
import com.secureapi.scanner.target.Target;
import com.secureapi.scanner.target.TargetDeletedEvent;
import com.secureapi.scanner.target.TargetRepository;
import com.secureapi.scanner.target.TargetService;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@Transactional
public class ExperimentService {

	private static final List<ScanStatus> ACTIVE = List.of(ScanStatus.QUEUED, ScanStatus.RUNNING);

	private final ExperimentRepository experiments;
	private final ScanRepository scans;
	private final TargetService targetService;
	private final TargetRepository targets;
	private final ScanService scanService;
	private final ExperimentRunner runner;
	private final ExperimentAggregator aggregator;
	private final ExperimentState state;
	private final ScanCancellation scanCancellation;
	private final Executor executor;

	public ExperimentService(ExperimentRepository experiments, ScanRepository scans, TargetService targetService,
			TargetRepository targets, ScanService scanService, ExperimentRunner runner, ExperimentAggregator aggregator,
			ExperimentState state, ScanCancellation scanCancellation,
			@Qualifier(AsyncConfig.SCAN_EXECUTOR) Executor executor) {
		this.experiments = experiments;
		this.scans = scans;
		this.targetService = targetService;
		this.targets = targets;
		this.scanService = scanService;
		this.runner = runner;
		this.aggregator = aggregator;
		this.state = state;
		this.scanCancellation = scanCancellation;
		this.executor = executor;
	}

	public ExperimentResponse create(CurrentUser user, ExperimentRequest request) {
		Target target = targetService.requireAccessible(user, request.targetId());
		scanService.requireReady(target);
		if (target.getScenarioPath() == null || target.getControlAccountId() == null) {
			throw ApiException.unprocessable("Experiments need a target with a scenario endpoint and a control account");
		}
		if (experiments.existsByTargetIdAndStatusIn(target.getId(), ACTIVE)) {
			throw ApiException.conflict("An experiment on this target is already queued or running");
		}
		ScanOptions options = request.options() == null ? ScanOptions.defaults() : request.options().normalized();
		String name = request.name() == null || request.name().isBlank() ? "Experiment" : request.name().strip();
		Experiment experiment = experiments.save(new Experiment(user.id(), target.getId(), name, Json.write(options),
				Json.write(request.scenarios()),
				request.restoreScenario() == null || request.restoreScenario().isNull() ? null
						: Json.write(request.restoreScenario())));
		Long id = experiment.getId();
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				try {
					executor.execute(() -> runner.run(id));
				}
				catch (RejectedExecutionException ex) {
					state.finish(id, ScanStatus.FAILED, "Scan queue is full; try again later", null);
				}
			}
		});
		return toResponse(experiment);
	}

	@Transactional(readOnly = true)
	public List<ExperimentResponse> list(CurrentUser user) {
		List<Experiment> result = user.isAdmin() ? experiments.findAllByOrderByCreatedAtDesc()
				: experiments.findAllByOwnerUserIdOrderByCreatedAtDesc(user.id());
		return result.stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public ExperimentResponse get(CurrentUser user, Long id) {
		return toResponse(requireAccessible(user, id));
	}

	public ExperimentResponse cancel(CurrentUser user, Long id) {
		Experiment experiment = requireAccessible(user, id);
		if (experiment.getStatus().isTerminal()) {
			throw ApiException.conflict("Experiment has already finished");
		}
		state.requestCancel(id);
		scans.findAllByExperimentIdOrderByIdAsc(id).stream()
				.filter(s -> !s.getStatus().isTerminal())
				.forEach(s -> scanCancellation.request(s.getId()));
		if (experiment.getStatus() == ScanStatus.QUEUED) {
			experiment.setStatus(ScanStatus.CANCELLED);
		}
		return toResponse(experiment);
	}

	public void delete(CurrentUser user, Long id) {
		Experiment experiment = requireAccessible(user, id);
		if (!experiment.getStatus().isTerminal()) {
			throw ApiException.conflict("Cancel the experiment before deleting it");
		}
		scans.findAllByExperimentIdOrderByIdAsc(id).forEach(scanService::deleteWithData);
		experiments.delete(experiment);
	}

	@Transactional(readOnly = true)
	public Experiment requireAccessible(CurrentUser user, Long id) {
		return experiments.findById(id).filter(e -> user.isAdmin() || e.getOwnerUserId().equals(user.id()))
				.orElseThrow(() -> ApiException.notFound("Experiment not found"));
	}

	@Transactional(readOnly = true)
	public ExperimentResponse toResponse(Experiment e) {
		ExperimentAggregate live = e.getAggregateJson() == null
				? aggregator.aggregate(scans.findAllByExperimentIdOrderByIdAsc(e.getId())) : null;
		String targetName = targets.findById(e.getTargetId()).map(Target::getName).orElse(null);
		return ExperimentResponse.from(e, targetName, live);
	}

	@EventListener
	void onTargetDeleted(TargetDeletedEvent event) {
		List<Experiment> list = experiments.findAllByTargetIdOrderByCreatedAtDesc(event.targetId());
		if (list.stream().anyMatch(e -> !e.getStatus().isTerminal())) {
			throw ApiException.conflict("Cancel running experiments of this target before deleting it");
		}
		experiments.deleteAll(list);
	}

	@EventListener(ApplicationReadyEvent.class)
	void recover() {
		for (Experiment e : experiments.findAllByStatusIn(ACTIVE)) {
			state.finish(e.getId(), ScanStatus.FAILED, "Interrupted by a scanner restart", null);
		}
	}
}
