package com.secureapi.scanner.finding;

import com.secureapi.scanner.spec.EndpointAction;

public enum Severity {

	CRITICAL,
	HIGH,
	MEDIUM,
	LOW;

	/** Destroying foreign data is worst; disclosure and tampering are high; spoofed ownership is medium. */
	public static Severity of(EndpointAction action) {
		return switch (action) {
			case DELETE -> CRITICAL;
			case READ, UPDATE, PATCH, LIST -> HIGH;
			case CREATE -> MEDIUM;
			case OTHER -> LOW;
		};
	}
}
