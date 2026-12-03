package com.secureapi.scanner.spec.model;

import java.util.List;
import tools.jackson.databind.JsonNode;

/**
 * One operation extracted from a specification, with {@code $ref}s already resolved.
 *
 * @param requestBodySchema JSON schema of the {@code application/json} request body, or {@code null}
 * @param responseSchema JSON schema of the first 2xx JSON response, or {@code null}
 */
public record DiscoveredEndpoint(
		String method,
		String path,
		String operationId,
		String summary,
		List<String> tags,
		List<DiscoveredParameter> parameters,
		JsonNode requestBodySchema,
		boolean requestBodyRequired,
		JsonNode responseSchema) {
}
