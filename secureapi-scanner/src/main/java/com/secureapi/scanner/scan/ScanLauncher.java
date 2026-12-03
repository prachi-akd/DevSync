package com.secureapi.scanner.scan;

import com.secureapi.scanner.config.AsyncConfig;
import com.secureapi.scanner.engine.ScanEngine;
import com.secureapi.scanner.engine.ScanProgress;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Hands queued scans to the scan executor once the transaction that created them has committed. */
@Component
public class ScanLauncher {

	private static final Logger log = LoggerFactory.getLogger(ScanLauncher.class);

	private final Executor executor;
	private final ScanEngine engine;
	private final ScanProgress progress;
	private final ScanRepository scans;

	public ScanLauncher(@Qualifier(AsyncConfig.SCAN_EXECUTOR) Executor executor, ScanEngine engine,
			ScanProgress progress, ScanRepository scans) {
		this.executor = executor;
		this.engine = engine;
		this.progress = progress;
		this.scans = scans;
	}

	public void submitAfterCommit(Long scanId) {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					submit(scanId);
				}
			});
		}
		else {
			submit(scanId);
		}
	}

	private void submit(Long scanId) {
		try {
			executor.execute(() -> engine.execute(scanId));
		}
		catch (RejectedExecutionException ex) {
			progress.finish(scanId, ScanStatus.FAILED, "Scan queue is full; try again later");
		}
	}

	/** Scans interrupted by a restart cannot resume mid-run; queued stand-alone scans are re-submitted. */
	@EventListener(ApplicationReadyEvent.class)
	void recover() {
		for (Scan scan : scans.findAllByStatusIn(List.of(ScanStatus.RUNNING, ScanStatus.QUEUED))) {
			if (scan.getStatus() == ScanStatus.RUNNING || scan.getExperimentId() != null) {
				progress.finish(scan.getId(), ScanStatus.FAILED, "Interrupted by a scanner restart");
			}
			else {
				log.info("Re-submitting queued scan {}", scan.getId());
				submit(scan.getId());
			}
		}
	}
}
