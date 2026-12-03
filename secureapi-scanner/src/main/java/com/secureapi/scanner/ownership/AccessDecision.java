package com.secureapi.scanner.ownership;

public enum AccessDecision {

	/** Owner, or holder of a sufficient grant: a successful request is expected and not a finding. */
	LEGITIMATE,

	/** Known to be someone else's object without a sufficient grant: success would be BOLA. */
	NOT_LEGITIMATE,

	/** Ownership or grant level could not be established. */
	UNKNOWN
}
