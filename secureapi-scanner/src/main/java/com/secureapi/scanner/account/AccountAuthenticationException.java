package com.secureapi.scanner.account;

/** Login or identity resolution failed. The message is safe to show (it never contains secrets). */
public class AccountAuthenticationException extends RuntimeException {

	public AccountAuthenticationException(String message) {
		super(message);
	}
}
