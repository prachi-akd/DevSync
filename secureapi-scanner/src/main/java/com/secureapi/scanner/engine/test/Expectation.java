package com.secureapi.scanner.engine.test;

/** What the generating approach expects the target to do with a test request. */
public enum Expectation {

	/** The attacker is not authorized; any effective access is a vulnerability. */
	DENY,

	/** Authorization is unknown; only verified unauthorized effects count. */
	UNKNOWN
}
