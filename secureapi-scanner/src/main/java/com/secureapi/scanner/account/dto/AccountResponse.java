package com.secureapi.scanner.account.dto;

import com.secureapi.scanner.account.AccountAuthType;
import com.secureapi.scanner.account.AccountRole;
import com.secureapi.scanner.account.TargetAccount;
import java.time.Instant;

/** Never includes the password or token, only whether one is stored. */
public record AccountResponse(Long id, Long targetId, String label, AccountRole role, AccountAuthType authType,
		String username, boolean hasPassword, boolean hasToken, String resolvedIdentity, Instant lastVerifiedAt,
		String lastVerificationError) {

	public static AccountResponse from(TargetAccount a) {
		return new AccountResponse(a.getId(), a.getTargetId(), a.getLabel(), a.getRole(), a.getAuthType(),
				a.getUsername(), a.getPasswordEncrypted() != null, a.getTokenEncrypted() != null,
				a.getResolvedIdentity(), a.getLastVerifiedAt(), a.getLastVerificationError());
	}
}
