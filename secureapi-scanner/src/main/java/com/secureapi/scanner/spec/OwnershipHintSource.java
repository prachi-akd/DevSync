package com.secureapi.scanner.spec;

public enum OwnershipHintSource {

	/** {@code x-secureapi-ownership} extension supplied by the API author. */
	SPEC_EXTENSION,

	/** Inferred from response-schema property names such as {@code ownerId}. */
	SCHEMA_HEURISTIC,

	NONE
}
