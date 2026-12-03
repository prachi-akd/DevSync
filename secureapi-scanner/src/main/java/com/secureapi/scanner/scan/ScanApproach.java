package com.secureapi.scanner.scan;

public enum ScanApproach {

	/** Conventional identifier manipulation: replay other users' identifiers, judge by status code. */
	BASELINE,

	/** Proposed: ownership-aware test selection plus response/state verification. */
	OWNERSHIP_AWARE
}
