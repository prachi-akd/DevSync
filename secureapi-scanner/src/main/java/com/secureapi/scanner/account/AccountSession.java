package com.secureapi.scanner.account;

/**
 * An authenticated test account during a scan. Lives only in memory; {@link #toString()} masks the
 * token so it cannot leak through logging.
 *
 * @param identity the account's own user identifier on the target (from the identity endpoint), or
 * {@code null} if it could not be determined
 */
public record AccountSession(Long accountId, String label, String username, AccountRole role, String token,
		String identity) {

	@Override
	public String toString() {
		return "AccountSession[" + label + " (" + username + "), identity=" + identity + ", token=***]";
	}
}
