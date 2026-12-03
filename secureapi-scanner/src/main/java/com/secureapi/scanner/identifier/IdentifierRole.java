package com.secureapi.scanner.identifier;

public enum IdentifierRole {

	/** References the object being accessed (e.g. {@code /students/{id}}, {@code studentId}). */
	OBJECT_REFERENCE,

	/** Assigns or references an owning principal (e.g. {@code ownerId} in a create body). */
	OWNER_REFERENCE
}
