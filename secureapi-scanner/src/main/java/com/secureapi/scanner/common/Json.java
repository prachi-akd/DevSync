package com.secureapi.scanner.common;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Shared mapper for places outside Spring injection (JPA converters, static helpers). */
public final class Json {

	public static final JsonMapper MAPPER = JsonMapper.builder().build();

	private Json() {
	}

	public static String write(Object value) {
		return value == null ? null : MAPPER.writeValueAsString(value);
	}

	public static JsonNode read(String json) {
		return json == null || json.isBlank() ? null : MAPPER.readTree(json);
	}

	/** Reads a dotted path such as {@code data.accessToken} or {@code user.id}. */
	public static JsonNode at(JsonNode node, String dottedPath) {
		if (node == null || dottedPath == null || dottedPath.isBlank()) {
			return null;
		}
		JsonNode current = node;
		for (String part : dottedPath.split("\\.")) {
			current = current.path(part);
		}
		return current.isMissingNode() || current.isNull() ? null : current;
	}

	/** Scalar value as a string ({@code 101}, {@code "abc"}), or {@code null} for objects, arrays and nulls. */
	public static String scalar(JsonNode node) {
		if (node == null || node.isNull() || node.isMissingNode() || node.isContainer()) {
			return null;
		}
		return node.asString();
	}
}
