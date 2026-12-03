package com.secureapi.scanner.ownership;

import com.secureapi.scanner.spec.EndpointAction;
import java.util.Locale;

/** Level of access a non-owner has been legitimately granted to an object. */
public enum AccessPermission {

	READ,

	/** Read and modify (PUT/PATCH); deletion stays with the owner. */
	WRITE,

	/** Every operation, including DELETE. */
	FULL;

	public boolean allows(EndpointAction action) {
		return switch (action) {
			case READ, LIST -> true;
			case UPDATE, PATCH -> this == WRITE || this == FULL;
			case DELETE -> this == FULL;
			case CREATE, OTHER -> false;
		};
	}

	/** Lenient parsing of permission names published by targets ({@code read}, {@code EDIT}, {@code admin}, ...). */
	public static AccessPermission parse(String value) {
		if (value == null) {
			return READ;
		}
		return switch (value.trim().toUpperCase(Locale.ROOT)) {
			case "WRITE", "EDIT", "EDITOR", "UPDATE", "READ_WRITE", "RW" -> WRITE;
			case "FULL", "ADMIN", "OWNER", "MANAGE", "ALL" -> FULL;
			default -> READ;
		};
	}
}
