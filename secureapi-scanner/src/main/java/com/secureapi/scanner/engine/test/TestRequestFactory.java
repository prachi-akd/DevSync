package com.secureapi.scanner.engine.test;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.engine.ScanContext;
import com.secureapi.scanner.http.TestRequest;
import com.secureapi.scanner.identifier.IdentifierClassifier;
import com.secureapi.scanner.identifier.IdentifierLocation;
import com.secureapi.scanner.identifier.IdentifierType;
import com.secureapi.scanner.identifier.ObjectIdentifier;
import com.secureapi.scanner.spec.ApiEndpoint;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** Turns a {@link TestCase} into a concrete HTTP request with the attacker's credentials. */
@Component
public class TestRequestFactory {

	private final PayloadGenerator payloads;

	public TestRequestFactory(PayloadGenerator payloads) {
		this.payloads = payloads;
	}

	/** The request plus the canary written by it (for tamper verification), if any. */
	public record PreparedRequest(TestRequest request, String canaryField, String canaryValue) {
	}

	/**
	 * @param baseView a view of the target object used to keep PUT bodies realistic, or {@code null}
	 */
	public PreparedRequest build(ScanContext ctx, TestCase tc, JsonNode baseView) {
		ApiEndpoint e = tc.endpoint();
		ObjectIdentifier id = tc.identifier();
		String path = e.getPath();
		String query = "";
		if (id != null && id.location() == IdentifierLocation.PATH) {
			path = path.replace("{" + id.name() + "}", encode(tc.value()));
		}
		else if (id != null && id.location() == IdentifierLocation.QUERY) {
			query = "?" + encode(id.name()) + "=" + encode(tc.value());
		}

		JsonNode schema = Json.read(e.getRequestBodySchema());
		Set<String> skip = new HashSet<>();
		e.getIdentifiers().stream().filter(i -> i.location() == IdentifierLocation.BODY)
				.forEach(i -> skip.add(topLevel(i.jsonPointer())));

		ObjectNode body = null;
		String canaryField = null;
		String canaryValue = null;
		switch (tc.action()) {
			case UPDATE -> {
				PayloadGenerator.Payload p = payloads.full(schema, baseView, skip);
				body = p.body();
				canaryField = p.canaryField();
				canaryValue = p.canaryValue();
			}
			case PATCH -> {
				PayloadGenerator.Payload p = payloads.minimal(schema, skip);
				body = p.body();
				canaryField = p.canaryField();
				canaryValue = p.canaryValue();
			}
			case CREATE -> {
				PayloadGenerator.Payload p = payloads.full(schema, null, skip);
				body = p.body();
				canaryField = p.canaryField();
				canaryValue = p.canaryValue();
				if (id != null && id.location() == IdentifierLocation.BODY) {
					set(body, id, tc.value());
				}
			}
			default -> {
				if (id != null && id.location() == IdentifierLocation.BODY) {
					body = Json.MAPPER.createObjectNode();
					set(body, id, tc.value());
				}
			}
		}
		String url = ctx.url(path) + query;
		String json = body == null ? null : Json.write(body);
		return new PreparedRequest(TestRequest.of(e.getMethod(), url, tc.attacker().token(), json), canaryField,
				canaryValue);
	}

	/**
	 * The object identifier of an endpoint able to carry {@code value}: the path or query identifier
	 * if its type accepts the value, otherwise the body field whose type matches (for lookups with
	 * both an integer and a UUID field).
	 */
	public static Optional<ObjectIdentifier> identifierFor(ApiEndpoint e, String value) {
		List<ObjectIdentifier> refs = e.objectReferences();
		Optional<ObjectIdentifier> located = refs.stream()
				.filter(i -> i.location() != IdentifierLocation.BODY)
				.findFirst();
		if (located.isPresent()) {
			return located.filter(i -> accepts(i, value));
		}
		boolean uuid = IdentifierClassifier.looksLikeUuid(value);
		return refs.stream()
				.filter(i -> uuid ? i.type() != IdentifierType.INTEGER : i.type() != IdentifierType.UUID)
				.findFirst();
	}

	/** Whether an identifier can carry a value of this shape. */
	public static boolean accepts(ObjectIdentifier id, String value) {
		return switch (id.type()) {
			case INTEGER -> IdentifierClassifier.looksLikeInteger(value);
			case UUID -> IdentifierClassifier.looksLikeUuid(value);
			case STRING -> true;
		};
	}

	private static void set(ObjectNode body, ObjectIdentifier id, String value) {
		String[] tokens = id.jsonPointer().substring(1).split("/");
		ObjectNode current = body;
		for (int i = 0; i < tokens.length - 1; i++) {
			String token = unescape(tokens[i]);
			JsonNode next = current.get(token);
			if (next == null || !next.isObject()) {
				next = Json.MAPPER.createObjectNode();
				current.set(token, next);
			}
			current = (ObjectNode) next;
		}
		String field = unescape(tokens[tokens.length - 1]);
		if (id.type() == IdentifierType.INTEGER && IdentifierClassifier.looksLikeInteger(value)) {
			current.put(field, Long.parseLong(value));
		}
		else {
			current.put(field, value);
		}
	}

	private static String topLevel(String pointer) {
		if (pointer == null || pointer.length() < 2) {
			return "";
		}
		String first = pointer.substring(1).split("/")[0];
		return unescape(first);
	}

	private static String unescape(String token) {
		return token.replace("~1", "/").replace("~0", "~");
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
	}
}
