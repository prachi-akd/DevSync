package com.secureapi.scanner.spec.parse;

import com.secureapi.scanner.spec.model.ParsedSpec;
import tools.jackson.databind.JsonNode;

/**
 * A source of API structure. OpenAPI 3 and Swagger 2 are implemented; other formats (for example
 * Postman collections) plug in by adding another implementation.
 */
public interface ApiSpecImporter {

	boolean supports(JsonNode document);

	ParsedSpec parse(JsonNode document);
}
