package com.secureapi.scanner.finding;

/** How a finding compares with the target's published ground truth (lab targets only). */
public enum GroundTruthClassification {
	TRUE_POSITIVE,
	FALSE_POSITIVE,

	/** The target publishes no ground truth. */
	NOT_AVAILABLE
}
