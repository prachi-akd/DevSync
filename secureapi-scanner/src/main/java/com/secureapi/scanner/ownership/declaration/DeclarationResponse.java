package com.secureapi.scanner.ownership.declaration;

import java.time.Instant;
import java.util.List;

public record DeclarationResponse(Long id, String resourcePath, String objectId, Long ownerAccountId,
		List<GrantDeclaration> grants, String note, Instant createdAt) {

	public static DeclarationResponse from(OwnershipDeclaration d) {
		return new DeclarationResponse(d.getId(), d.getResourcePath(), d.getObjectId(), d.getOwnerAccountId(),
				d.getGrants(), d.getNote(), d.getCreatedAt());
	}
}
