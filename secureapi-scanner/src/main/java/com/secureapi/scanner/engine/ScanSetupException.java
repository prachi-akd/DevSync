package com.secureapi.scanner.engine;

/** A scan cannot start because the target or its accounts are not configured adequately. */
public class ScanSetupException extends RuntimeException {

	public ScanSetupException(String message) {
		super(message);
	}
}
