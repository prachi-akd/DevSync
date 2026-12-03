package com.secureapi.scanner.engine.test;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.identifier.IdentifierClassifier;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Generates schema-valid request bodies. Values respect {@code enum}, {@code format}, numeric bounds
 * and length limits so the target's validation does not reject a test before authorization is
 * evaluated. Read-only properties are omitted.
 */
@Component
public class PayloadGenerator {

	public static final String CANARY_PREFIX = "SecureAPI-canary-";
	private static final int MAX_DEPTH = 4;

	public record Payload(ObjectNode body, String canaryField, String canaryValue) {
	}

	public static String newCanary() {
		byte[] bytes = new byte[4];
		ThreadLocalRandom.current().nextBytes(bytes);
		return CANARY_PREFIX + HexFormat.of().formatHex(bytes);
	}

	/**
	 * A full body for the schema. Values from {@code base} (e.g. the object as its owner sees it) are
	 * reused where the schema allows them; the canary goes into the first free-text property.
	 *
	 * @param skipFields properties never written (identifiers that the caller sets itself)
	 */
	public Payload full(JsonNode schema, JsonNode base, Set<String> skipFields) {
		ObjectNode body = Json.MAPPER.createObjectNode();
		if (schema == null) {
			return new Payload(body, null, null);
		}
		JsonNode properties = schema.path("properties");
		for (Map.Entry<String, JsonNode> p : properties.properties()) {
			String name = p.getKey();
			JsonNode propertySchema = p.getValue();
			if (skipFields.contains(name) || propertySchema.path("readOnly").asBoolean(false)) {
				continue;
			}
			JsonNode reused = base == null ? null : base.get(name);
			if (reused != null && !reused.isNull() && compatible(propertySchema, reused)) {
				body.set(name, reused);
			}
			else if (!IdentifierClassifier.isIdentifierName(name)) {
				body.set(name, example(propertySchema, name, 0));
			}
		}
		String canaryField = canaryField(schema, skipFields);
		String canary = null;
		if (canaryField != null) {
			canary = fit(newCanary(), properties.path(canaryField));
			body.put(canaryField, canary);
		}
		return new Payload(body, canaryField, canary);
	}

	/** A minimal body that changes only the canary field (for PATCH). */
	public Payload minimal(JsonNode schema, Set<String> skipFields) {
		String canaryField = canaryField(schema, skipFields);
		if (canaryField == null) {
			return full(schema, null, skipFields);
		}
		ObjectNode body = Json.MAPPER.createObjectNode();
		String canary = fit(newCanary(), schema.path("properties").path(canaryField));
		body.put(canaryField, canary);
		return new Payload(body, canaryField, canary);
	}

	/** First free-text property (no enum or format, pattern accepts the canary), not an identifier. */
	static String canaryField(JsonNode schema, Set<String> skipFields) {
		if (schema == null) {
			return null;
		}
		for (Map.Entry<String, JsonNode> p : schema.path("properties").properties()) {
			JsonNode s = p.getValue();
			boolean plainString = "string".equals(s.path("type").asString("")) && !s.has("enum") && !s.has("format")
					&& patternAcceptsCanary(s) && !s.path("readOnly").asBoolean(false);
			int maxLength = s.path("maxLength").asInt(Integer.MAX_VALUE);
			if (plainString && maxLength >= 8 && !skipFields.contains(p.getKey())
					&& !IdentifierClassifier.isIdentifierName(p.getKey())) {
				return p.getKey();
			}
		}
		return null;
	}

	private static boolean patternAcceptsCanary(JsonNode schema) {
		String pattern = schema.path("pattern").asString(null);
		if (pattern == null) {
			return true;
		}
		try {
			return Pattern.compile(pattern).matcher(CANARY_PREFIX + "0123abcd").find();
		}
		catch (PatternSyntaxException ex) {
			return false;
		}
	}

	JsonNode example(JsonNode schema, String name, int depth) {
		if (schema.has("example") && !schema.get("example").isNull()) {
			return schema.get("example");
		}
		JsonNode enumValues = schema.get("enum");
		if (enumValues != null && enumValues.isArray() && !enumValues.isEmpty()) {
			return enumValues.get(0);
		}
		String type = schema.path("type").asString(schema.has("properties") ? "object" : "string");
		return switch (type) {
			case "integer" -> Json.MAPPER.getNodeFactory().numberNode((long) number(schema, 2020));
			case "number" -> Json.MAPPER.getNodeFactory().numberNode(number(schema, 5.0));
			case "boolean" -> Json.MAPPER.getNodeFactory().booleanNode(true);
			case "array" -> array(schema, name, depth);
			case "object" -> object(schema, depth);
			default -> Json.MAPPER.getNodeFactory().stringNode(string(schema, name));
		};
	}

	private JsonNode array(JsonNode schema, String name, int depth) {
		ArrayNode array = Json.MAPPER.createArrayNode();
		if (schema.path("minItems").asInt(0) > 0 && schema.has("items") && depth < MAX_DEPTH) {
			array.add(example(schema.get("items"), name, depth + 1));
		}
		return array;
	}

	private JsonNode object(JsonNode schema, int depth) {
		ObjectNode node = Json.MAPPER.createObjectNode();
		if (depth >= MAX_DEPTH) {
			return node;
		}
		for (Map.Entry<String, JsonNode> p : schema.path("properties").properties()) {
			if (!p.getValue().path("readOnly").asBoolean(false) && !IdentifierClassifier.isIdentifierName(p.getKey())) {
				node.set(p.getKey(), example(p.getValue(), p.getKey(), depth + 1));
			}
		}
		return node;
	}

	private static double number(JsonNode schema, double preferred) {
		double min = schema.has("minimum") ? schema.get("minimum").asDouble() : Double.NEGATIVE_INFINITY;
		double max = schema.has("maximum") ? schema.get("maximum").asDouble() : Double.POSITIVE_INFINITY;
		if (preferred >= min && preferred <= max) {
			return preferred;
		}
		return Double.isFinite(min) ? min : Math.max(0, Math.min(1, max));
	}

	private static String string(JsonNode schema, String name) {
		String value = switch (schema.path("format").asString("")) {
			case "email" -> "secureapi.test@example.org";
			case "uuid" -> "00000000-0000-4000-8000-000000000000";
			case "date" -> "2000-01-01";
			case "date-time" -> "2000-01-01T00:00:00Z";
			case "uri", "url" -> "https://example.org/";
			default -> "SecureAPI " + name;
		};
		return fit(value, schema);
	}

	private static String fit(String value, JsonNode schema) {
		int max = schema.path("maxLength").asInt(Integer.MAX_VALUE);
		int min = schema.path("minLength").asInt(0);
		String result = value.length() > max ? value.substring(0, max) : value;
		StringBuilder padded = new StringBuilder(result);
		while (padded.length() < min) {
			padded.append('x');
		}
		return padded.toString();
	}

	private static boolean compatible(JsonNode schema, JsonNode value) {
		String type = schema.path("type").asString("");
		return switch (type) {
			case "string" -> value.isString();
			case "integer" -> value.isIntegralNumber();
			case "number" -> value.isNumber();
			case "boolean" -> value.isBoolean();
			case "array" -> value.isArray();
			case "object" -> value.isObject();
			default -> true;
		};
	}
}
