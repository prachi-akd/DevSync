package com.secureapi.scanner.finding;

import com.secureapi.scanner.spec.EndpointAction;

/** Action-specific remediation guidance (OWASP API Security Top 10, API1:2023). */
public final class Remediation {

	private static final String COMMON = " Derive the caller's identity only from the validated token, never from "
			+ "request data, and enforce the check in a single reusable authorization component so every "
			+ "operation on the resource applies the same rule. Add automated tests that call each operation "
			+ "with a second user's token.";

	private Remediation() {
	}

	public static String forAction(EndpointAction action) {
		String specific = switch (action) {
			case READ -> "Before returning the object, verify that the authenticated user owns it or holds an explicit "
					+ "read grant; otherwise respond 404 (or 403) without any object data.";
			case UPDATE, PATCH -> "Load the object and verify that the caller owns it or holds a write grant before "
					+ "applying any change; reject the request without modifying state otherwise.";
			case DELETE -> "Restrict deletion to the object's owner (or an explicitly authorized role) and verify "
					+ "ownership before deleting.";
			case CREATE -> "Ignore or reject client-supplied owner fields; set the owner server-side from the "
					+ "authenticated user unless the caller has an administrative role.";
			case LIST -> "Filter collection queries by the authenticated user's ownership and grants in the data-access "
					+ "layer instead of returning all records.";
			case OTHER -> "Verify object-level authorization for this operation.";
		};
		return specific + COMMON;
	}
}
