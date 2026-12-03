package com.secureapi.scanner.auth;

import com.secureapi.scanner.user.Role;
import com.secureapi.scanner.user.ScannerUser;

/** Authenticated scanner operator, resolved from the JWT subject. */
public record CurrentUser(Long id, String username, Role role) {

	public static CurrentUser from(ScannerUser user) {
		return new CurrentUser(user.getId(), user.getUsername(), user.getRole());
	}

	public boolean isAdmin() {
		return role == Role.ADMIN;
	}
}
