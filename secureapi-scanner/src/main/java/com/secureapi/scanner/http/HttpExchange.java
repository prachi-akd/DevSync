package com.secureapi.scanner.http;

/**
 * Result of one request. {@code status} is {@code -1} when no response was received, in which case
 * {@code error} describes the transport failure.
 */
public record HttpExchange(TestRequest request, int status, String contentType, String body, long durationMs,
		String error) {

	public boolean isSuccess() {
		return status >= 200 && status < 300;
	}

	public boolean isTransportError() {
		return status < 0;
	}

	@Override
	public String toString() {
		return "HttpExchange[" + request + " -> " + status + " in " + durationMs + "ms]";
	}
}
