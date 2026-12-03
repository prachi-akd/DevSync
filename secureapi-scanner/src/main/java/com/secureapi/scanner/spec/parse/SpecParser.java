package com.secureapi.scanner.spec.parse;

import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.spec.model.ParsedSpec;
import java.util.List;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.yaml.YAMLMapper;

/** Reads a JSON or YAML document and hands it to the first importer that understands it. */
@Component
public class SpecParser {

	private static final int MAX_SPEC_BYTES = 5 * 1024 * 1024;

	private final ObjectMapper jsonMapper;
	private final YAMLMapper yamlMapper = YAMLMapper.builder().build();
	private final List<ApiSpecImporter> importers;

	public SpecParser(ObjectMapper jsonMapper, List<ApiSpecImporter> importers) {
		this.jsonMapper = jsonMapper;
		this.importers = importers;
	}

	public ParsedSpec parse(String content) {
		if (content == null || content.isBlank()) {
			throw ApiException.badRequest("Specification is empty");
		}
		if (content.length() > MAX_SPEC_BYTES) {
			throw ApiException.badRequest("Specification exceeds 5 MB");
		}
		JsonNode document = read(content.strip());
		return importers.stream()
				.filter(i -> i.supports(document))
				.findFirst()
				.orElseThrow(() -> ApiException.unprocessable(
						"Unsupported specification: expected OpenAPI 3.x or Swagger 2.0"))
				.parse(document);
	}

	private JsonNode read(String content) {
		try {
			JsonNode node = content.startsWith("{") ? jsonMapper.readTree(content) : yamlMapper.readTree(content);
			if (node == null || !node.isObject()) {
				throw ApiException.badRequest("Specification must be a JSON or YAML object");
			}
			return node;
		}
		catch (JacksonException ex) {
			throw ApiException.badRequest("Specification is not valid JSON or YAML");
		}
	}
}
