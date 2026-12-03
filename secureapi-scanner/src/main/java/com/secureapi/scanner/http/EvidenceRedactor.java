package com.secureapi.scanner.http;

import com.secureapi.scanner.common.Json;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Produces evidence that is safe to store and show: credentials and tokens are masked in headers
 * and JSON bodies, and stray JWTs anywhere in text are replaced.
 */
public final class EvidenceRedactor {

	private static final String MASK = "***REDACTED***";
	private static final int MAX_EVIDENCE_CHARS = 4000;
	private static final Set<String> SENSITIVE_KEYS = Set.of("password", "passwd", "secret", "token", "accesstoken",
			"access_token", "refreshtoken", "refresh_token", "idtoken", "id_token", "authorization", "apikey",
			"api_key", "clientsecret", "client_secret");
	private static final Pattern JWT = Pattern.compile("eyJ[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]*");

	private EvidenceRedactor() {
	}

	public static String request(TestRequest request) {
		StringBuilder sb = new StringBuilder();
		sb.append(request.method()).append(' ').append(request.url()).append('\n');
		for (Map.Entry<String, String> h : request.headers().entrySet()) {
			String value = "authorization".equalsIgnoreCase(h.getKey()) ? redactAuthorization(h.getValue())
					: h.getValue();
			sb.append(h.getKey()).append(": ").append(value).append('\n');
		}
		if (request.body() != null) {
			sb.append('\n').append(body(request.body()));
		}
		return truncate(sb.toString());
	}

	public static String response(HttpExchange exchange) {
		if (exchange.isTransportError()) {
			return "No response: " + exchange.error();
		}
		StringBuilder sb = new StringBuilder("HTTP ").append(exchange.status());
		if (exchange.contentType() != null) {
			sb.append("\nContent-Type: ").append(exchange.contentType());
		}
		if (exchange.body() != null && !exchange.body().isEmpty()) {
			sb.append("\n\n").append(body(exchange.body()));
		}
		return truncate(sb.toString());
	}

	public static String body(String body) {
		if (body == null) {
			return null;
		}
		String trimmed = body.strip();
		if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
			try {
				JsonNode node = Json.MAPPER.readTree(trimmed);
				mask(node);
				return JWT.matcher(Json.MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(node))
						.replaceAll(MASK);
			}
			catch (JacksonException ignored) {
				// fall through to plain-text redaction
			}
		}
		return JWT.matcher(body).replaceAll(MASK);
	}

	private static void mask(JsonNode node) {
		if (node instanceof ObjectNode object) {
			for (String name : Set.copyOf(object.propertyNames())) {
				if (SENSITIVE_KEYS.contains(name.toLowerCase(Locale.ROOT))) {
					object.put(name, MASK);
				}
				else {
					mask(object.get(name));
				}
			}
		}
		else if (node instanceof ArrayNode array) {
			array.forEach(EvidenceRedactor::mask);
		}
	}

	private static String redactAuthorization(String value) {
		int space = value.indexOf(' ');
		return (space > 0 ? value.substring(0, space + 1) : "") + MASK;
	}

	private static String truncate(String value) {
		return value.length() <= MAX_EVIDENCE_CHARS ? value
				: value.substring(0, MAX_EVIDENCE_CHARS) + "\n... [truncated]";
	}
}
