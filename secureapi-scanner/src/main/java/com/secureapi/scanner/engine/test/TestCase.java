package com.secureapi.scanner.engine.test;

import com.secureapi.scanner.account.AccountSession;
import com.secureapi.scanner.identifier.ObjectIdentifier;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.spec.ApiEndpoint;
import com.secureapi.scanner.spec.EndpointAction;

/**
 * One cross-account authorization probe.
 *
 * @param identifier the manipulated identifier, or {@code null} for collection tests
 * @param value the identifier value placed in the request
 * @param victim the account believed to own the object, or {@code null} if unknown
 * @param canonicalObjectId the object's primary id (UUID values mapped back), used for evaluation
 */
public record TestCase(ScanApproach approach, ApiEndpoint endpoint, EndpointAction action,
		ObjectIdentifier identifier, String value, AccountSession attacker, AccountSession victim,
		String resourcePath, String canonicalObjectId, String objectUuid, Expectation expectation, String rationale) {

	public boolean isMutating() {
		return action.isMutating();
	}

	public String identifierLabel() {
		return identifier == null ? null : identifier.describe();
	}
}
