package com.secureapi.scanner.spec;

public enum EndpointAction {

	LIST,
	READ,
	CREATE,
	UPDATE,
	PATCH,
	DELETE,
	OTHER;

	public boolean isMutating() {
		return this == CREATE || this == UPDATE || this == PATCH || this == DELETE;
	}

	/** Execution order: read-only first and DELETE last, so tests disturb each other as little as possible. */
	public int executionOrder() {
		return switch (this) {
			case READ -> 0;
			case LIST -> 1;
			case PATCH -> 2;
			case UPDATE -> 3;
			case CREATE -> 4;
			case DELETE -> 5;
			case OTHER -> 6;
		};
	}
}
