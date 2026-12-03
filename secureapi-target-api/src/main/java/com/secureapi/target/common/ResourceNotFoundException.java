package com.secureapi.target.common;

public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String message) {
		super(message);
	}

	public static ResourceNotFoundException student() {
		return new ResourceNotFoundException(ApiErrorMessages.STUDENT_NOT_FOUND);
	}
}
