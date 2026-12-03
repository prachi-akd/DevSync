package com.secureapi.scanner.auth.dto;

import com.secureapi.scanner.user.UserResponse;

public record TokenResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {

	@Override
	public String toString() {
		return "TokenResponse[accessToken=***, tokenType=" + tokenType + ", user=" + user + "]";
	}
}
