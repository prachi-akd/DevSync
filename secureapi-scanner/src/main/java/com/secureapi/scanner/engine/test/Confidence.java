package com.secureapi.scanner.engine.test;

public enum Confidence {

	/** Confirmed by an independent observation (owner re-read, ownership of returned data). */
	HIGH,

	/** Supported by the attacker's own response content. */
	MEDIUM,

	/** Inferred from the status code alone. */
	LOW
}
