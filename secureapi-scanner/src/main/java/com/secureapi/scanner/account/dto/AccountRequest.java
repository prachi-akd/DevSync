package com.secureapi.scanner.account.dto;

import com.secureapi.scanner.account.AccountAuthType;
import com.secureapi.scanner.account.AccountRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AccountRequest(
		@NotBlank @Size(max = 60) String label,
		@NotNull AccountRole role,
		@NotNull AccountAuthType authType,
		@Size(max = 120) String username,
		@Schema(description = "Write-only. Leave empty on update to keep the stored password.") @Size(max = 256) String password,
		@Schema(description = "Write-only bearer token for STATIC_TOKEN accounts.") @Size(max = 6000) String token) {

	@Override
	public String toString() {
		return "AccountRequest[label=" + label + ", role=" + role + ", authType=" + authType + ", username=" + username
				+ ", password=***, token=***]";
	}
}
