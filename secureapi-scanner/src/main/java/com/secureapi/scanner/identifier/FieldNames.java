package com.secureapi.scanner.identifier;

import java.util.List;

/** Conventional field names for owners and alternate (UUID) identifiers. */
public final class FieldNames {

	public static final List<String> OWNER_CANDIDATES = List.of("ownerId", "owner_id", "userId", "user_id",
			"createdBy", "created_by", "authorId", "author_id", "accountId", "account_id", "creatorId");

	public static final List<String> UUID_CANDIDATES = List.of("publicId", "public_id", "uuid", "guid", "externalId",
			"external_id");

	private FieldNames() {
	}
}
