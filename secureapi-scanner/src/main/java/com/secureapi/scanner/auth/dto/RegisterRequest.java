package com.secureapi.scanner.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank @Size(min = 3, max = 64) @Pattern(regexp = "[A-Za-z0-9._-]+", message = "letters, digits, . _ - only") String username,
		@NotBlank @Email @Size(max = 160) String email,
		@NotBlank @Size(min = 10, max = 128, message = "must be 10-128 characters") String password) {

	@Override
	public String toString() {
		return "RegisterRequest[username=" + username + ", email=" + email + ", password=***]";
	}
}
