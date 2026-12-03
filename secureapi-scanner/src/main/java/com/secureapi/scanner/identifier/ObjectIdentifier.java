package com.secureapi.scanner.identifier;

/**
 * An identifier slot in a request.
 *
 * @param jsonPointer location inside the JSON body (RFC 6901, e.g. {@code /student/id}); {@code null}
 * for path and query identifiers
 */
public record ObjectIdentifier(String name, IdentifierLocation location, IdentifierType type, IdentifierRole role,
		String jsonPointer) {

	public String describe() {
		return switch (location) {
			case PATH -> "path parameter {" + name + "}";
			case QUERY -> "query parameter ?" + name;
			case BODY -> "body field " + jsonPointer;
		};
	}
}
