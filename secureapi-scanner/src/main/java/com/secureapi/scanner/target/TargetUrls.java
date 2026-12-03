package com.secureapi.scanner.target;

/** Joins a target base URL with an API path without doubling or dropping slashes. */
public final class TargetUrls {

	private TargetUrls() {
	}

	public static String join(String baseUrl, String path) {
		String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
		if (path == null || path.isEmpty()) {
			return base;
		}
		return base + (path.startsWith("/") ? path : "/" + path);
	}
}
