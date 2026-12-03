package com.secureapi.scanner.engine.analysis;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.http.HttpExchange;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

/** Classifies responses beyond the status code and extracts the objects they contain. */
@Component
public class ResponseAnalyzer {

	private static final Pattern DENIAL_TEXT = Pattern.compile(
			"access denied|not allowed|forbidden|unauthori[sz]ed|permission denied|not permitted|no permission",
			Pattern.CASE_INSENSITIVE);
	private static final List<String> WRAPPER_FIELDS = List.of("content", "items", "data", "results", "records");

	public ResponseClass classify(HttpExchange exchange) {
		if (exchange.isTransportError()) {
			return ResponseClass.NETWORK_ERROR;
		}
		int status = exchange.status();
		if (status == 401 || status == 403) {
			return ResponseClass.DENIED;
		}
		if (status == 404 || status == 410) {
			return ResponseClass.NOT_FOUND;
		}
		if (status >= 500) {
			return ResponseClass.SERVER_ERROR;
		}
		if (status >= 400 || status < 200 || status >= 300) {
			return ResponseClass.CLIENT_ERROR;
		}
		return isSoftDenial(parse(exchange)) ? ResponseClass.SOFT_DENIAL : ResponseClass.SUCCESS;
	}

	/**
	 * A 2xx body that signals failure: {@code success|ok: false}, an {@code error} field without any
	 * object data, or denial wording in a top-level message.
	 */
	boolean isSoftDenial(JsonNode body) {
		if (body == null || !body.isObject()) {
			return false;
		}
		for (String flag : List.of("success", "ok")) {
			JsonNode value = body.get(flag);
			if (value != null && value.isBoolean() && !value.asBoolean()) {
				return true;
			}
		}
		boolean hasError = body.hasNonNull("error") || body.hasNonNull("errors");
		boolean hasData = body.has("id") || body.has("data") || body.has("content") || body.has("items");
		if (hasError && !hasData) {
			return true;
		}
		for (String field : List.of("message", "error", "detail", "status")) {
			JsonNode value = body.get(field);
			if (value != null && value.isString() && DENIAL_TEXT.matcher(value.asString()).find() && !hasData) {
				return true;
			}
		}
		return false;
	}

	public JsonNode parse(HttpExchange exchange) {
		if (exchange.body() == null || exchange.body().isBlank()) {
			return null;
		}
		String contentType = exchange.contentType() == null ? "" : exchange.contentType().toLowerCase(Locale.ROOT);
		String trimmed = exchange.body().strip();
		if (!contentType.contains("json") && !trimmed.startsWith("{") && !trimmed.startsWith("[")) {
			return null;
		}
		try {
			return Json.read(trimmed);
		}
		catch (JacksonException ex) {
			return null;
		}
	}

	/** Objects in a response: the body itself, the elements of an array, or of a common wrapper field. */
	public List<JsonNode> extractObjects(JsonNode body) {
		List<JsonNode> result = new ArrayList<>();
		if (body == null) {
			return result;
		}
		if (body.isArray()) {
			body.forEach(n -> {
				if (n.isObject()) {
					result.add(n);
				}
			});
			return result;
		}
		if (body.isObject()) {
			for (String wrapper : WRAPPER_FIELDS) {
				JsonNode inner = body.get(wrapper);
				if (inner != null && inner.isArray()) {
					return extractObjects(inner);
				}
			}
			result.add(body);
		}
		return result;
	}
}
