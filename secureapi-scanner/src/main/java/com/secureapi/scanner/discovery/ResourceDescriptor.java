package com.secureapi.scanner.discovery;

import com.secureapi.scanner.spec.OwnershipHintSource;

/**
 * How objects of one resource collection are identified and attributed.
 *
 * @param ownerField field holding the owning user's identifier, or {@code null} if unknown
 */
public record ResourceDescriptor(String resourcePath, String idField, String uuidField, String ownerField,
		OwnershipHintSource hintSource) {

	public ResourceDescriptor withDetectedFields(String detectedId, String detectedUuid, String detectedOwner) {
		return new ResourceDescriptor(resourcePath, idField != null ? idField : detectedId,
				uuidField != null ? uuidField : detectedUuid, ownerField != null ? ownerField : detectedOwner,
				hintSource == OwnershipHintSource.NONE && detectedOwner != null ? OwnershipHintSource.SCHEMA_HEURISTIC
						: hintSource);
	}
}
