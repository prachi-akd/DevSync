package com.secureapi.scanner.spec.parse;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * Inlines local {@code $ref}s and flattens {@code allOf} so later stages work on a self-contained
 * schema. Recursive schemas are cut off at {@link #MAX_DEPTH} or when a reference cycle is detected.
 */
public class SchemaResolver {

	private static final int MAX_DEPTH = 12;

	private final JsonNode root;

	public SchemaResolver(JsonNode root) {
		this.root = root;
	}

	public JsonNode resolve(JsonNode node) {
		return node == null || node.isMissingNode() || node.isNull() ? null : resolve(node, new HashSet<>(), 0);
	}

	/** Follows a {@code $ref} chain for non-schema components (parameters, request bodies). */
	public JsonNode dereference(JsonNode node) {
		JsonNode current = node;
		Set<String> seen = new HashSet<>();
		while (current != null && current.has("$ref")) {
			String ref = current.get("$ref").asString();
			if (!seen.add(ref)) {
				return null;
			}
			current = lookup(ref);
		}
		return current;
	}

	private JsonNode resolve(JsonNode node, Set<String> activeRefs, int depth) {
		if (depth > MAX_DEPTH) {
			return JsonNodeFactory.instance.objectNode();
		}
		if (node.has("$ref")) {
			String ref = node.get("$ref").asString();
			if (activeRefs.contains(ref)) {
				ObjectNode cyclic = JsonNodeFactory.instance.objectNode();
				cyclic.put("x-secureapi-cyclic-ref", ref);
				return cyclic;
			}
			JsonNode target = lookup(ref);
			if (target == null) {
				return JsonNodeFactory.instance.objectNode();
			}
			activeRefs.add(ref);
			JsonNode resolved = resolve(target, activeRefs, depth + 1);
			activeRefs.remove(ref);
			return resolved;
		}
		if (node.isObject()) {
			ObjectNode out = JsonNodeFactory.instance.objectNode();
			for (Map.Entry<String, JsonNode> e : node.properties()) {
				if (!"allOf".equals(e.getKey())) {
					out.set(e.getKey(), resolve(e.getValue(), activeRefs, depth + 1));
				}
			}
			if (node.has("allOf")) {
				mergeAllOf(out, node.get("allOf"), activeRefs, depth);
			}
			if (!out.has("type") && out.has("properties")) {
				out.put("type", "object");
			}
			return out;
		}
		if (node.isArray()) {
			ArrayNode out = JsonNodeFactory.instance.arrayNode();
			for (JsonNode item : node) {
				out.add(resolve(item, activeRefs, depth + 1));
			}
			return out;
		}
		return node;
	}

	private void mergeAllOf(ObjectNode out, JsonNode allOf, Set<String> activeRefs, int depth) {
		ObjectNode properties = out.has("properties") && out.get("properties").isObject()
				? (ObjectNode) out.get("properties")
				: JsonNodeFactory.instance.objectNode();
		ArrayNode required = out.has("required") && out.get("required").isArray()
				? (ArrayNode) out.get("required")
				: JsonNodeFactory.instance.arrayNode();
		for (JsonNode part : allOf) {
			JsonNode resolved = resolve(part, activeRefs, depth + 1);
			resolved.path("properties").properties().forEach(p -> properties.set(p.getKey(), p.getValue()));
			resolved.path("required").forEach(required::add);
			resolved.properties().stream()
					.filter(p -> p.getKey().startsWith("x-") && !out.has(p.getKey()))
					.forEach(p -> out.set(p.getKey(), p.getValue()));
		}
		out.set("properties", properties);
		if (!required.isEmpty()) {
			out.set("required", required);
		}
		out.put("type", "object");
	}

	private JsonNode lookup(String ref) {
		if (!ref.startsWith("#/")) {
			return null;
		}
		JsonNode target = root.at(ref.substring(1));
		return target.isMissingNode() ? null : target;
	}
}
