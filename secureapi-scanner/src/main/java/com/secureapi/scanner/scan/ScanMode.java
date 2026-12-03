package com.secureapi.scanner.scan;

import java.util.List;

public enum ScanMode {

	BASELINE(List.of(ScanApproach.BASELINE)),
	OWNERSHIP_AWARE(List.of(ScanApproach.OWNERSHIP_AWARE)),

	/** Both approaches against the same freshly reset target, for side-by-side evaluation. */
	COMPARATIVE(List.of(ScanApproach.BASELINE, ScanApproach.OWNERSHIP_AWARE));

	private final List<ScanApproach> approaches;

	ScanMode(List<ScanApproach> approaches) {
		this.approaches = approaches;
	}

	public List<ScanApproach> approaches() {
		return approaches;
	}
}
