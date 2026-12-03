package com.secureapi.scanner.experiment;

import com.secureapi.scanner.scan.ScanStatus;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Persists experiment progress in short transactions and tracks cancellation requests. */
@Component
public class ExperimentState {

	private final ExperimentRepository experiments;
	private final Set<Long> cancelled = ConcurrentHashMap.newKeySet();

	public ExperimentState(ExperimentRepository experiments) {
		this.experiments = experiments;
	}

	@Transactional
	public boolean start(Long id) {
		return experiments.findById(id).filter(e -> e.getStatus() == ScanStatus.QUEUED).map(e -> {
			e.setStatus(ScanStatus.RUNNING);
			e.setStartedAt(Instant.now());
			return true;
		}).orElse(false);
	}

	@Transactional
	public void update(Long id, int progress, String phase) {
		experiments.findById(id).ifPresent(e -> {
			e.setProgress(progress);
			e.setPhase(phase);
		});
	}

	@Transactional
	public void finish(Long id, ScanStatus status, String error, String aggregateJson) {
		experiments.findById(id).ifPresent(e -> {
			e.setStatus(status);
			e.setErrorMessage(error);
			e.setAggregateJson(aggregateJson);
			e.setFinishedAt(Instant.now());
			e.setPhase(status.name());
			if (status == ScanStatus.COMPLETED || status == ScanStatus.PARTIAL) {
				e.setProgress(100);
			}
		});
		cancelled.remove(id);
	}

	public void requestCancel(Long id) {
		cancelled.add(id);
	}

	public boolean isCancelled(Long id) {
		return cancelled.contains(id);
	}
}
