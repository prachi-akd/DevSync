package com.secureapi.target.sharing;

public enum SharePermission {

	/** Grantee may read the student (GET). */
	READ,

	/** Grantee may read and modify the student (GET, PUT, PATCH), but not delete it. */
	WRITE;

	public boolean allowsWrite() {
		return this == WRITE;
	}
}
