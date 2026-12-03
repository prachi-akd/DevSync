package com.secureapi.scanner.engine;

public class ScanCancelledException extends RuntimeException {

	public ScanCancelledException() {
		super("Scan cancelled");
	}
}
