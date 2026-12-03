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

/** Swagger 2.0 support: body parameters become the request body schema. */
@Component
@Order(2)
public class Swagger2Importer implements ApiSpecImporter {

	@Override
	public boolean supports(JsonNode document) {
		return "2.0".equals(document.path("swagger").asString(""));
	}

	@Override
	public ParsedSpec parse(JsonNode document) {
		SchemaResolver resolver = new SchemaResolver(document);
		List<DiscoveredEndpoint> endpoints = new ArrayList<>();
		for (Map.Entry<String, JsonNode> pathEntry : document.path("paths").properties()) {
			JsonNode pathItem = pathEntry.getValue();
			for (String method : OpenApi3Importer.METHODS) {
				JsonNode operation = pathItem.get(method);
				if (operation != null && operation.isObject()) {
					endpoints.add(parseOperation(resolver, pathEntry.getKey(), method, pathItem, operation));
				}
			}
		}
		String host = document.path("host").asString(null);
		String scheme = document.path("schemes").path(0).asString("https");
		String serverUrl = host == null ? null : scheme + "://" + host + document.path("basePath").asString("");
		JsonNode info = document.path("info");
		return new ParsedSpec(SpecFormat.SWAGGER_2, info.path("title").asString("Untitled API"),
				info.path("version").asString(""), serverUrl, endpoints, List.of());
	}

	private DiscoveredEndpoint parseOperation(SchemaResolver resolver, String path, String method, JsonNode pathItem,
			JsonNode operation) {
		Map<String, DiscoveredParameter> parameters = new LinkedHashMap<>();
		JsonNode[] bodySchema = { null };
		boolean[] bodyRequired = { false };
		for (JsonNode list : new JsonNode[] { pathItem.path("parameters"), operation.path("parameters") }) {
			for (JsonNode raw : list) {
				JsonNode p = resolver.dereference(raw);
				if (p == null) {
					continue;
				}
				String in = p.path("in").asString("query");
				if ("body".equals(in)) {
					bodySchema[0] = resolver.resolve(p.get("schema"));
					bodyRequired[0] = p.path("required").asBoolean(false);
				}
				else {
					parameters.put(in + ":" + p.path("name").asString(),
							new DiscoveredParameter(p.path("name").asString(), in,
									p.path("required").asBoolean("path".equals(in)), p.path("type").asString("string"),
									p.path("format").asString(null)));
				}
			}
		}
		JsonNode responseSchema = null;
		for (Map.Entry<String, JsonNode> e : operation.path("responses").properties()) {
			if (e.getKey().startsWith("2") && e.getValue().has("schema")) {
				responseSchema = resolver.resolve(e.getValue().get("schema"));
				break;
			}
		}
		List<String> tags = new ArrayList<>();
		operation.path("tags").forEach(t -> tags.add(t.asString()));
		return new DiscoveredEndpoint(method.toUpperCase(Locale.ROOT), path, operation.path("operationId").asString(null),
				operation.path("summary").asString(null), tags, List.copyOf(parameters.values()), bodySchema[0],
				bodyRequired[0], responseSchema);
	}
}
