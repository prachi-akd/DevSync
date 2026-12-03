package com.secureapi.target.authorization;

public enum AuthorizationMode {

	/** Ownership, sharing and role rules are enforced. */
	SECURE,

	/** Only authentication is checked; any authenticated user can act on any object (BOLA). */
	VULNERABLE
}
