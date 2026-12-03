package com.secureapi.scanner.engine.test;

import com.secureapi.scanner.engine.analysis.ResponseClass;
import java.util.List;

/**
 * Result of executing and judging one test case.
 *
 * @param exposedObjectIds for collection tests, the foreign objects that were exposed
 * @param verificationEvidence redacted description of the verification step, if any
 */
public record TestOutcome(Verdict verdict, Confidence confidence, ResponseClass responseClass, String reason,
		String verificationMethod, String verificationEvidence, List<String> exposedObjectIds) {

	public static TestOutcome of(Verdict verdict, Confidence confidence, ResponseClass responseClass, String reason) {
		return new TestOutcome(verdict, confidence, responseClass, reason, null, null, List.of());
	}

	public TestOutcome withVerification(String method, String evidence) {
		return new TestOutcome(verdict, confidence, responseClass, reason, method, evidence, exposedObjectIds);
	}

	public TestOutcome withExposed(List<String> ids) {
		return new TestOutcome(verdict, confidence, responseClass, reason, verificationMethod, verificationEvidence,
				List.copyOf(ids));
	}
}
