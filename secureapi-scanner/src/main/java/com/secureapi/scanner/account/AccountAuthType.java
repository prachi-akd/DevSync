package com.secureapi.scanner.account;

public enum AccountAuthType {

	/** Scanner logs in with username and password through the target's login endpoint. */
	CREDENTIALS,

	/** A pre-issued bearer token is used as-is. */
	STATIC_TOKEN
}
