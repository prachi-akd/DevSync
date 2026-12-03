package com.secureapi.scanner.ownership;

/** Where an ownership fact came from. Each source can be switched off per scan for ablation studies. */
public enum OwnershipSource {

	/** OpenAPI: owner/identifier fields from the {@code x-secureapi-ownership} extension or schema names. */
	SPECIFICATION,

	/** Live responses: objects each account sees, and the owner field values inside them. */
	RESPONSE,

	/** Ownership and sharing declared by the researcher. Authoritative. */
	USER_PROVIDED,

	/** Ownership and sharing published by the target's metadata endpoint. Authoritative. */
	TARGET_METADATA;

	public boolean isAuthoritative() {
		return this == USER_PROVIDED || this == TARGET_METADATA;
	}
}
