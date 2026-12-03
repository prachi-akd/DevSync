package com.secureapi.scanner.evaluation;

/**
 * Cost of a run. {@code scannerRequests} excludes lab-control traffic (reset, ground truth), which
 * a production deployment would not issue.
 */
public record Efficiency(int candidateTests, int prunedTests, int executedTests, int discoveryRequests,
		int testRequests, int verificationRequests, int scannerRequests, int controlRequests, long durationMs,
		Double requestsPerTruePositive) {
}
