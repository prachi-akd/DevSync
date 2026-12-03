package com.secureapi.target.authorization;

/**
 * How a secure endpoint signals a denied object-level access. Varying this lets experiments measure
 * how response analysis copes with different, all legitimate, denial conventions.
 */
public enum DenialStyle {

	/** 403 Forbidden with an error body. */
	FORBIDDEN,

	/** 404 Not Found, indistinguishable from a missing object (hides object existence). */
	NOT_FOUND,

	/** 200 OK with {@code "success": false}; a common source of status-code-only false positives. */
	OK_WITH_ERROR_BODY
}
