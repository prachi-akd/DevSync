package com.secureapi.scanner.engine;

import java.util.EnumMap;
import java.util.Map;

/** Counts requests per purpose for efficiency metrics and enforces the per-scan request budget. */
public final class RequestLedger {

	private final Map<RequestPurpose, Integer> counts = new EnumMap<>(RequestPurpose.class);
	private final int maxScannerRequests;

	public RequestLedger(int maxScannerRequests) {
		this.maxScannerRequests = maxScannerRequests;
		for (RequestPurpose p : RequestPurpose.values()) {
			counts.put(p, 0);
		}
	}

	public synchronized void charge(RequestPurpose purpose) {
		if (purpose != RequestPurpose.CONTROL && scannerRequests() >= maxScannerRequests) {
			throw new RequestBudgetExceededException(maxScannerRequests);
		}
		counts.merge(purpose, 1, Integer::sum);
	}

	public synchronized int count(RequestPurpose purpose) {
		return counts.get(purpose);
	}

	/** Requests attributable to the scanning technique (everything except lab control). */
	public synchronized int scannerRequests() {
		return counts.get(RequestPurpose.DISCOVERY) + counts.get(RequestPurpose.TEST)
				+ counts.get(RequestPurpose.VERIFICATION);
	}

	public synchronized Snapshot snapshot() {
		return new Snapshot(counts.get(RequestPurpose.DISCOVERY), counts.get(RequestPurpose.TEST),
				counts.get(RequestPurpose.VERIFICATION), counts.get(RequestPurpose.CONTROL));
	}

	public record Snapshot(int discovery, int test, int verification, int control) {

		public int scannerTotal() {
			return discovery + test + verification;
		}
	}
}
