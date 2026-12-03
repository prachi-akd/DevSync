package com.secureapi.scanner.engine;

public class RequestBudgetExceededException extends RuntimeException {

	public RequestBudgetExceededException(int limit) {
		super("Request budget of " + limit + " requests reached");
	}
}
