package com.secureapi.scanner.spec.parse;

import com.secureapi.scanner.spec.SpecFormat;
import com.secureapi.scanner.spec.model.DiscoveredEndpoint;
import com.secureapi.scanner.spec.model.DiscoveredParameter;
import com.secureapi.scanner.spec.model.ParsedSpec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
@Order(1)
public class OpenApi3Importer implements ApiSpecImporter {

	static final List<String> METHODS = List.of("get", "post", "put", "patch", "delete");

	@Override
	public boolean supports(JsonNode document) {
		return document.path("openapi").asString("").startsWith("3.");
	}

	@Override
	public ParsedSpec parse(JsonNode document) {
		SchemaResolver resolver = new SchemaResolver(document);
		List<String> warnings = new ArrayList<>();
		List<DiscoveredEndpoint> endpoints = new ArrayList<>();

		for (Map.Entry<String, JsonNode> pathEntry : document.path("paths").properties()) {
			String path = pathEntry.getKey();
			JsonNode pathItem = resolver.dereference(pathEntry.getValue());
			if (pathItem == null) {
				warnings.add("Unresolvable path item " + path);
				continue;
			}
			for (String method : METHODS) {
				JsonNode operation = pathItem.get(method);
				if (operation == null || !operation.isObject()) {
					continue;
				}
				endpoints.add(parseOperation(resolver, path, method, pathItem, operation, warnings));
			}
		}

		JsonNode info = document.path("info");
		String serverUrl = document.path("servers").path(0).path("url").asString(null);
		return new ParsedSpec(SpecFormat.OPENAPI_3, info.path("title").asString("Untitled API"),
				info.path("version").asString(""), serverUrl, endpoints, warnings);
	}

	private DiscoveredEndpoint parseOperation(SchemaResolver resolver, String path, String method, JsonNode pathItem,
			JsonNode operation, List<String> warnings) {
		Map<String, DiscoveredParameter> parameters = new LinkedHashMap<>();
		collectParameters(resolver, pathItem.path("parameters"), parameters);
		collectParameters(resolver, operation.path("parameters"), parameters);

		JsonNode requestBodySchema = null;
		boolean requestBodyRequired = false;
		JsonNode requestBody = resolver.dereference(operation.get("requestBody"));
		if (requestBody != null) {
			requestBodyRequired = requestBody.path("required").asBoolean(false);
			requestBodySchema = resolver.resolve(jsonSchema(requestBody.path("content")));
			if (requestBodySchema == null) {
				warnings.add(method.toUpperCase(Locale.ROOT) + " " + path + ": request body has no JSON schema");
			}
		}

		List<String> tags = new ArrayList<>();
		operation.path("tags").forEach(t -> tags.add(t.asString()));

		return new DiscoveredEndpoint(method.toUpperCase(Locale.ROOT), path,
				operation.path("operationId").asString(null), operation.path("summary").asString(null), tags,
				List.copyOf(parameters.values()), requestBodySchema, requestBodyRequired,
				resolver.resolve(successResponseSchema(resolver, operation.path("responses"))));
	}

	private void collectParameters(SchemaResolver resolver, JsonNode list, Map<String, DiscoveredParameter> out) {
		for (JsonNode raw : list) {
			JsonNode p = resolver.dereference(raw);
			if (p == null || !p.has("name")) {
				continue;
			}
			JsonNode schema = resolver.resolve(p.get("schema"));
			String type = schema == null ? "string" : schema.path("type").asString("string");
			String format = schema == null ? null : schema.path("format").asString(null);
			String in = p.path("in").asString("query");
			out.put(in + ":" + p.get("name").asString(),
					new DiscoveredParameter(p.get("name").asString(), in,
							p.path("required").asBoolean("path".equals(in)), type, format));
		}
	}

	private JsonNode successResponseSchema(SchemaResolver resolver, JsonNode responses) {
		for (Map.Entry<String, JsonNode> e : responses.properties()) {
			if (e.getKey().startsWith("2")) {
				JsonNode response = resolver.dereference(e.getValue());
				JsonNode schema = response == null ? null : jsonSchema(response.path("content"));
				if (schema != null) {
					return schema;
				}
			}
		}
		return null;
	}

	/** Picks the schema of the first JSON-like media type ({@code application/json}, {@code *+json}, {@code *}/{@code *}). */
	static JsonNode jsonSchema(JsonNode content) {
		for (Map.Entry<String, JsonNode> media : content.properties()) {
			String type = media.getKey().toLowerCase(Locale.ROOT);
			if (type.contains("json") || "*/*".equals(type)) {
				JsonNode schema = media.getValue().get("schema");
				if (schema != null) {
					return schema;
				}
			}
		}
		return null;
	}
}
