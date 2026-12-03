package com.secureapi.scanner.identifier;

public enum IdentifierType {

	INTEGER,
	UUID,

	/** Declared as a plain string; may accept an integer ID, a UUID, or both. */
	STRING
}
