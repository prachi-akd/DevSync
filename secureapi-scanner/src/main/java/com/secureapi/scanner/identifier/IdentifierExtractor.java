package com.secureapi.scanner.identifier;

import com.secureapi.scanner.spec.model.DiscoveredEndpoint;
import com.secureapi.scanner.spec.model.DiscoveredParameter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Finds object identifiers in path parameters, query parameters and (nested) JSON request bodies.
 * Path parameters are always treated as identifiers when their name or type suggests one; query and
 * body fields additionally require an identifier-like name.
 */
@Component
public class IdentifierExtractor {

	private static final int MAX_BODY_DEPTH = 5;

	public List<ObjectIdentifier> extract(DiscoveredEndpoint endpoint) {
		List<ObjectIdentifier> result = new ArrayList<>();
		for (DiscoveredParameter p : endpoint.parameters()) {
			if ("path".equals(p.in()) && (IdentifierClassifier.isIdentifierName(p.name()) || isIdType(p))) {
				result.add(new ObjectIdentifier(p.name(), IdentifierLocation.PATH,
						IdentifierClassifier.typeOf(p.type(), p.format(), p.name()), IdentifierClassifier.roleOf(p.name()),
						null));
			}
			else if ("query".equals(p.in()) && IdentifierClassifier.isIdentifierName(p.name())) {
				result.add(new ObjectIdentifier(p.name(), IdentifierLocation.QUERY,
						IdentifierClassifier.typeOf(p.type(), p.format(), p.name()), IdentifierClassifier.roleOf(p.name()),
						null));
			}
		}
		if (endpoint.requestBodySchema() != null) {
			walkBody(endpoint.requestBodySchema(), "", 0, result);
		}
		return result;
	}

	private void walkBody(JsonNode schema, String pointer, int depth, List<ObjectIdentifier> out) {
		if (depth > MAX_BODY_DEPTH || schema == null) {
			return;
		}
		JsonNode properties = schema.path("properties");
		if (properties.isObject()) {
			for (Map.Entry<String, JsonNode> property : properties.properties()) {
				String name = property.getKey();
				JsonNode propertySchema = property.getValue();
				String childPointer = pointer + "/" + escape(name);
				String type = propertySchema.path("type").asString("");
				if (IdentifierClassifier.isIdentifierName(name) && isScalar(type)) {
					out.add(new ObjectIdentifier(name, IdentifierLocation.BODY,
							IdentifierClassifier.typeOf(type, propertySchema.path("format").asString(""), name),
							IdentifierClassifier.roleOf(name), childPointer));
				}
				else if ("object".equals(type) || propertySchema.has("properties")) {
					walkBody(propertySchema, childPointer, depth + 1, out);
				}
			}
		}
	}

	private static boolean isIdType(DiscoveredParameter p) {
		return "integer".equals(p.type()) || "uuid".equalsIgnoreCase(p.format());
	}

	private static boolean isScalar(String type) {
		return type.isEmpty() || "string".equals(type) || "integer".equals(type) || "number".equals(type);
	}

	private static String escape(String token) {
		return token.replace("~", "~0").replace("/", "~1");
	}
}
