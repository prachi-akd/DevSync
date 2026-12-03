package com.secureapi.scanner.spec.dto;

import com.secureapi.scanner.identifier.ObjectIdentifier;
import com.secureapi.scanner.spec.ApiEndpoint;
import com.secureapi.scanner.spec.EndpointAction;
import com.secureapi.scanner.spec.OwnershipHintSource;
import java.util.List;

public record EndpointResponse(Long id, String method, String path, String operationId, String summary,
		List<String> tags, EndpointAction action, String resourcePath, List<ObjectIdentifier> identifiers,
		String ownerField, String idField, String uuidField, OwnershipHintSource hintSource,
		boolean returnsCollection, boolean testable, String notTestableReason, boolean excluded,
		String excludedReason, boolean scannable) {

	public static EndpointResponse from(ApiEndpoint e) {
		List<String> tags = e.getTags() == null || e.getTags().isBlank() ? List.of() : List.of(e.getTags().split(","));
		return new EndpointResponse(e.getId(), e.getMethod(), e.getPath(), e.getOperationId(), e.getSummary(), tags,
				e.getAction(), e.getResourcePath(), e.getIdentifiers(), e.getOwnerField(), e.getIdField(),
				e.getUuidField(), e.getHintSource(), e.isReturnsCollection(), e.isTestable(), e.getNotTestableReason(),
				e.isExcluded(), e.getExcludedReason(), e.isScannable());
	}
}
