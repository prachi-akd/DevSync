package com.secureapi.scanner.engine.analysis;

public enum ResponseClass {

	SUCCESS,

	/** 2xx status whose body nevertheless reports a failure or denial. */
	SOFT_DENIAL,

	/** 401 or 403. */
	DENIED,

	/** 404 or 410. */
	NOT_FOUND,

	CLIENT_ERROR,
	SERVER_ERROR,
	NETWORK_ERROR;

	public boolean isEffectiveSuccess() {
		return this == SUCCESS;
	}
}
