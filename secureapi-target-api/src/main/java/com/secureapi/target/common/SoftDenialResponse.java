package com.secureapi.target.common;

/** Body returned with HTTP 200 when the denial style is {@code OK_WITH_ERROR_BODY}. */
public record SoftDenialResponse(boolean success, String error, String message) {

	public static SoftDenialResponse accessDenied() {
		return new SoftDenialResponse(false, "ACCESS_DENIED", "You are not allowed to access this resource");
	}
}
