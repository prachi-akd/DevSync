package com.secureapi.target.auth.dto;

import com.secureapi.target.user.dto.UserResponse;

public record TokenResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {

	@Override
	public String toString() {
		return "TokenResponse[accessToken=***, tokenType=" + tokenType + ", expiresIn=" + expiresIn + ", user=" + user
				+ "]";
	}
}
