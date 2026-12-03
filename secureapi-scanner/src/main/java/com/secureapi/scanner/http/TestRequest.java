package com.secureapi.scanner.http;

import java.util.LinkedHashMap;
import java.util.Map;

/** An HTTP request to a target API. {@link #toString()} never reveals the Authorization header. */
public record TestRequest(String method, String url, Map<String, String> headers, String body) {

	public TestRequest {
		headers = Map.copyOf(headers == null ? Map.of() : headers);
	}

	public static TestRequest of(String method, String url, String bearerToken, String body) {
		Map<String, String> headers = new LinkedHashMap<>();
		headers.put("Accept", "application/json");
		if (body != null) {
			headers.put("Content-Type", "application/json");
		}
		if (bearerToken != null) {
			headers.put("Authorization", "Bearer " + bearerToken);
		}
		return new TestRequest(method, url, headers, body);
	}

	@Override
	public String toString() {
		return "TestRequest[" + method + " " + url + "]";
	}
}
