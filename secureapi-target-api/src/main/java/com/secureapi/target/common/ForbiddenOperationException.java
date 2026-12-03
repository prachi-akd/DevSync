package com.secureapi.target.common;

/** Always rendered as 403, independent of the scenario (used by non-experimental endpoints). */
public class ForbiddenOperationException extends RuntimeException {

	public ForbiddenOperationException(String message) {
		super(message);
	}
}
