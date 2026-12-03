package com.secureapi.scanner.target.dto;

import com.secureapi.scanner.target.Target;
import java.time.Instant;

public record TargetResponse(
		Long id,
		String name,
		String baseUrl,
		String description,
		boolean authorizationConfirmed,
		String loginPath,
		String loginUsernameField,
		String loginPasswordField,
		String tokenJsonPath,
		String identityPath,
		String identityIdField,
		String resetPath,
		String groundTruthPath,
		String ownershipMetadataPath,
		String scenarioPath,
		Long controlAccountId,
		long endpointCount,
		long accountCount,
		Instant createdAt,
		Instant updatedAt) {

	public static TargetResponse from(Target t, long endpointCount, long accountCount) {
		return new TargetResponse(t.getId(), t.getName(), t.getBaseUrl(), t.getDescription(),
				t.isAuthorizationConfirmed(), t.getLoginPath(), t.getLoginUsernameField(), t.getLoginPasswordField(),
				t.getTokenJsonPath(), t.getIdentityPath(), t.getIdentityIdField(), t.getResetPath(),
				t.getGroundTruthPath(), t.getOwnershipMetadataPath(), t.getScenarioPath(), t.getControlAccountId(),
				endpointCount, accountCount, t.getCreatedAt(), t.getUpdatedAt());
	}
}
