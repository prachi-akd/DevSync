package com.secureapi.target.auth;

import com.secureapi.target.user.AppUser;
import com.secureapi.target.user.Role;
import java.util.UUID;

/** Authenticated caller, resolved from the JWT subject on every request. */
public record CurrentUser(Long id, UUID publicId, String username, Role role) {

	public static CurrentUser from(AppUser user) {
		return new CurrentUser(user.getId(), user.getPublicId(), user.getUsername(), user.getRole());
	}

	public boolean isAdmin() {
		return role == Role.ADMIN;
	}
}
