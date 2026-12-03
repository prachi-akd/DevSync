package com.secureapi.scanner.engine;

import com.secureapi.scanner.scan.ScanRepository;
import com.secureapi.scanner.scan.ScanStatus;
import java.time.Instant;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Persists scan state in short transactions so the UI can poll a running scan. */
@Component
public class ScanProgress {

	private final ScanRepository scans;

	public ScanProgress(ScanRepository scans) {
		this.scans = scans;
	}

	@Transactional
	public void update(Long scanId, int percent, String phase) {
		scans.findById(scanId).ifPresent(scan -> {
			scan.setProgress(percent);
			scan.setPhase(phase);
		});
	}

	/** @return {@code false} if the scan is no longer queued (e.g. cancelled before it started) */
	@Transactional
	public boolean start(Long scanId) {
		return scans.findById(scanId).filter(s -> s.getStatus() == ScanStatus.QUEUED).map(scan -> {
			scan.setStatus(ScanStatus.RUNNING);
			scan.setStartedAt(Instant.now());
			scan.setPhase("Starting");
			return true;
		}).orElse(false);
	}

	@Transactional
	public void finish(Long scanId, ScanStatus status, String error) {
		scans.findById(scanId).ifPresent(scan -> {
			scan.setStatus(status);
			scan.setErrorMessage(error);
			scan.setFinishedAt(Instant.now());
			if (status == ScanStatus.COMPLETED || status == ScanStatus.PARTIAL) {
				scan.setProgress(100);
			}
			scan.setPhase(switch (status) {
				case COMPLETED -> "Completed";
				case PARTIAL -> "Completed partially (request budget reached)";
				case CANCELLED -> "Cancelled";
				case FAILED -> "Failed";
				default -> scan.getPhase();
			});
		});
	}

	/** Maps progress within one approach run onto that run's band of the overall scan. */
	public record Band(Long scanId, int start, int width) {

		public int at(double fraction) {
			return start + (int) Math.round(width * Math.max(0, Math.min(1, fraction)));
		}
	}
}
