package com.secureapi.scanner.engine;

import com.secureapi.scanner.account.AccountAuthenticationException;
import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.scan.Scan;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.scan.ScanOptions;
import com.secureapi.scanner.scan.ScanRepository;
import com.secureapi.scanner.scan.ScanRun;
import com.secureapi.scanner.scan.ScanStatus;
import com.secureapi.scanner.target.Target;
import com.secureapi.scanner.target.TargetRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Executes a queued scan: every approach of its mode, in order, against the same target. */
@Component
public class ScanEngine {

	private static final Logger log = LoggerFactory.getLogger(ScanEngine.class);

	private final ScanRepository scans;
	private final TargetRepository targets;
	private final ApproachRunner runner;
	private final ScanProgress progress;
	private final ScanCancellation cancellation;

	public ScanEngine(ScanRepository scans, TargetRepository targets, ApproachRunner runner, ScanProgress progress,
			ScanCancellation cancellation) {
		this.scans = scans;
		this.targets = targets;
		this.runner = runner;
		this.progress = progress;
		this.cancellation = cancellation;
	}

	/** Runs the scan synchronously on the calling thread and returns its final status. */
	public ScanStatus execute(Long scanId) {
		if (!progress.start(scanId)) {
			cancellation.clear(scanId);
			return scans.findById(scanId).map(Scan::getStatus).orElse(ScanStatus.FAILED);
		}
		ScanStatus status = ScanStatus.COMPLETED;
		String error = null;
		try {
			Scan scan = scans.findById(scanId).orElseThrow();
			Target target = targets.findById(scan.getTargetId())
					.orElseThrow(() -> new ScanSetupException("Target no longer exists"));
			if (!target.isAuthorizationConfirmed()) {
				throw new ScanSetupException("Testing authorization for this target has not been confirmed");
			}
			ScanOptions options = Json.MAPPER.readValue(scan.getOptionsJson(), ScanOptions.class).normalized();
			List<ScanApproach> approaches = scan.getMode().approaches();
			int width = 100 / approaches.size();
			for (int i = 0; i < approaches.size(); i++) {
				cancellation.check(scanId);
				ScanRun run = runner.run(scanId, target, options, approaches.get(i),
						new ScanProgress.Band(scanId, i * width, width));
				if (run.getStatus() == ScanStatus.PARTIAL) {
					status = ScanStatus.PARTIAL;
				}
			}
		}
		catch (ScanCancelledException ex) {
			status = ScanStatus.CANCELLED;
		}
		catch (ScanSetupException | AccountAuthenticationException ex) {
			status = ScanStatus.FAILED;
			error = ex.getMessage();
		}
		catch (RuntimeException ex) {
			status = ScanStatus.FAILED;
			error = "Unexpected error: " + ex.getClass().getSimpleName();
			log.error("Scan {} failed", scanId, ex);
		}
		finally {
			cancellation.clear(scanId);
		}
		progress.finish(scanId, status, error);
		log.info("Scan {} finished with status {}", scanId, status);
		return status;
	}
}
