package com.secureapi.scanner.scan;

public enum ScanStatus {

	QUEUED,
	RUNNING,
	COMPLETED,

	/** Stopped early (request budget reached) but results so far are valid. */
	PARTIAL,
	FAILED,
	CANCELLED;

	public boolean isTerminal() {
		return this != QUEUED && this != RUNNING;
	}
}
