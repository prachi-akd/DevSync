package com.secureapi.scanner.ownership;

/**
 * Non-owner access to an object.
 *
 * @param permission granted level, or {@code null} when access was only observed in a response and
 * its level is unknown
 */
public record Grant(AccessPermission permission, OwnershipSource source) {

	public boolean isObservedOnly() {
		return permission == null;
	}
}
