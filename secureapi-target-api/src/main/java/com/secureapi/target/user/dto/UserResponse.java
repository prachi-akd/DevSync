package com.secureapi.target.user.dto;

import com.secureapi.target.user.AppUser;
import com.secureapi.target.user.Role;
import java.util.UUID;

public record UserResponse(Long id, UUID publicId, String username, String displayName, Role role) {

	public static UserResponse from(AppUser user) {
		return new UserResponse(user.getId(), user.getPublicId(), user.getUsername(), user.getDisplayName(),
				user.getRole());
	}
}
