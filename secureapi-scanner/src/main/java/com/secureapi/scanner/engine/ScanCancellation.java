package com.secureapi.scanner.engine;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Cooperative cancellation: the engine checks between tests, so a cancelled scan stops promptly. */
@Component
public class ScanCancellation {

	private final Set<Long> cancelled = ConcurrentHashMap.newKeySet();

	public void request(Long scanId) {
		cancelled.add(scanId);
	}

	public boolean isRequested(Long scanId) {
		return cancelled.contains(scanId);
	}

	public void check(Long scanId) {
		if (cancelled.contains(scanId)) {
			throw new ScanCancelledException();
		}
	}

	public void clear(Long scanId) {
		cancelled.remove(scanId);
	}
}
