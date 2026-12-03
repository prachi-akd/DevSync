package com.secureapi.scanner.engine.test;

public enum Verdict {

	VULNERABLE,
	NOT_VULNERABLE,

	/** The request succeeded but no unauthorized effect could be confirmed. */
	INCONCLUSIVE,

	/** The test could not be executed meaningfully (transport or server error). */
	ERROR
}
