package com.secureapi.scanner.engine.generation;

import com.secureapi.scanner.engine.test.TestCase;
import java.util.Comparator;

/** Reads first, destructive operations last, so earlier tests see unmodified data. */
final class TestOrdering {

	static final Comparator<TestCase> EXECUTION = Comparator
			.comparingInt((TestCase t) -> t.action().executionOrder())
			.thenComparing(t -> t.endpoint().label())
			.thenComparing(t -> t.attacker().label())
			.thenComparing(t -> t.value() == null ? "" : t.value());

	private TestOrdering() {
	}
}
