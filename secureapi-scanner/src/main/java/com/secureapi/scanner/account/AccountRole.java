package com.secureapi.scanner.account;

public enum AccountRole {

	/** Ordinary user: acts as attacker and victim in BOLA tests. */
	TEST_USER,

	/** Privileged lab account used only for reset, ground truth and metadata; never used in tests. */
	CONTROL
}
