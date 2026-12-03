package com.secureapi.scanner.scan.dto;

import com.secureapi.scanner.engine.analysis.ResponseClass;
import com.secureapi.scanner.engine.test.Confidence;
import com.secureapi.scanner.engine.test.Expectation;
import com.secureapi.scanner.engine.test.Verdict;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.scan.TestCaseRecord;
import com.secureapi.scanner.spec.EndpointAction;

public record TestCaseResponse(Long id, ScanApproach approach, int sequence, String endpoint, EndpointAction action,
		String identifier, String value, String objectId, String attacker, String victim, Expectation expectation,
		String rationale, int statusCode, ResponseClass responseClass, Verdict verdict, Confidence confidence,
		String reason, String verificationMethod, long durationMs) {

	public static TestCaseResponse from(TestCaseRecord t) {
		return new TestCaseResponse(t.getId(), t.getApproach(), t.getSequence(), t.getEndpointLabel(), t.getAction(),
				t.getIdentifier(), t.getValue(), t.getObjectId(), t.getAttackerLabel(), t.getVictimLabel(),
				t.getExpectation(), t.getRationale(), t.getStatusCode(), t.getResponseClass(), t.getVerdict(),
				t.getConfidence(), t.getReason(), t.getVerificationMethod(), t.getDurationMs());
	}
}
