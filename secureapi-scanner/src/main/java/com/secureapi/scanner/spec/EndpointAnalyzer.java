package com.secureapi.scanner.spec;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.identifier.FieldNames;
import com.secureapi.scanner.identifier.IdentifierClassifier;
import com.secureapi.scanner.identifier.IdentifierExtractor;
import com.secureapi.scanner.identifier.IdentifierLocation;
import com.secureapi.scanner.identifier.IdentifierRole;
import com.secureapi.scanner.identifier.ObjectIdentifier;
import com.secureapi.scanner.spec.model.DiscoveredEndpoint;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Turns discovered operations into {@link ApiEndpoint}s: infers the REST action and the resource
 * collection each operation acts on, and derives the owner/ID/UUID fields of that resource from the
 * specification. All endpoints of one resource share the same hints (so e.g. DELETE, which has no
 * response body, still knows the owner field).
 */
@Component
public class EndpointAnalyzer {

	static final String OWNERSHIP_EXTENSION = "x-secureapi-ownership";

	private static final List<String> OWNER_FIELD_CANDIDATES = FieldNames.OWNER_CANDIDATES;

	private static final List<String> UUID_FIELD_CANDIDATES = FieldNames.UUID_CANDIDATES;

	private final IdentifierExtractor identifierExtractor;

	public EndpointAnalyzer(IdentifierExtractor identifierExtractor) {
		this.identifierExtractor = identifierExtractor;
	}

	public List<ApiEndpoint> analyze(Long targetId, List<DiscoveredEndpoint> discovered, Set<String> controlPrefixes) {
		List<ApiEndpoint> endpoints = new ArrayList<>();
		Map<ApiEndpoint, DiscoveredEndpoint> sources = new HashMap<>();
		for (DiscoveredEndpoint d : discovered) {
			ApiEndpoint e = classify(targetId, d);
			applyExclusions(e, d, controlPrefixes);
			endpoints.add(e);
			sources.put(e, d);
			if (isFilterableCollection(e, d)) {
				ApiEndpoint byQuery = queryReadVariant(targetId, d, e);
				applyExclusions(byQuery, d, controlPrefixes);
				endpoints.add(byQuery);
				sources.put(byQuery, d);
			}
		}
		resolveBodyReferenceResources(endpoints);
		propagateResourceHints(endpoints, sources);
		return endpoints;
	}

	private ApiEndpoint classify(Long targetId, DiscoveredEndpoint d) {
		ApiEndpoint e = new ApiEndpoint(targetId, d.method(), d.path());
		e.setOperationId(d.operationId());
		e.setSummary(truncate(d.summary(), 500));
		e.setTags(truncate(String.join(",", d.tags()), 500));
		e.setRequestBodyRequired(d.requestBodyRequired());
		e.setRequestBodySchema(Json.write(d.requestBodySchema()));
		e.setReturnsCollection(d.responseSchema() != null && "array".equals(d.responseSchema().path("type").asString("")));

		List<ObjectIdentifier> identifiers = identifierExtractor.extract(d);
		e.setIdentifiers(identifiers);

		List<ObjectIdentifier> pathIds = byLocation(identifiers, IdentifierLocation.PATH);
		List<ObjectIdentifier> queryIds = byLocation(identifiers, IdentifierLocation.QUERY).stream()
				.filter(i -> i.role() == IdentifierRole.OBJECT_REFERENCE).toList();
		List<ObjectIdentifier> bodyObjectIds = byLocation(identifiers, IdentifierLocation.BODY).stream()
				.filter(i -> i.role() == IdentifierRole.OBJECT_REFERENCE).toList();
		List<ObjectIdentifier> bodyOwnerIds = byLocation(identifiers, IdentifierLocation.BODY).stream()
				.filter(i -> i.role() == IdentifierRole.OWNER_REFERENCE).toList();

		String method = d.method();
		if (pathIds.size() > 1) {
			e.setAction(EndpointAction.OTHER);
			e.setResourcePath(prefixBefore(d.path(), pathIds.get(0).name()));
			e.markNotTestable("Multiple path identifiers (nested resources are out of scope)");
		}
		else if (pathIds.size() == 1) {
			String placeholder = "{" + pathIds.get(0).name() + "}";
			e.setResourcePath(prefixBefore(d.path(), pathIds.get(0).name()));
			EndpointAction action = switch (method) {
				case "GET" -> EndpointAction.READ;
				case "PUT" -> EndpointAction.UPDATE;
				case "PATCH" -> EndpointAction.PATCH;
				case "DELETE" -> EndpointAction.DELETE;
				default -> EndpointAction.OTHER;
			};
			e.setAction(action);
			if (!d.path().endsWith(placeholder)) {
				e.markNotTestable("Sub-resource operation (out of scope)");
			}
			else if (action == EndpointAction.OTHER) {
				e.markNotTestable(method + " on an object path has no standard BOLA semantics");
			}
			else {
				e.markTestable();
			}
		}
		else if ("GET".equals(method) && !queryIds.isEmpty() && !(e.isReturnsCollection() && allOptional(d, queryIds))) {
			e.setAction(EndpointAction.READ);
			e.setResourcePath(d.path());
			e.markTestable();
		}
		else if ("GET".equals(method) && e.isReturnsCollection()) {
			e.setAction(EndpointAction.LIST);
			e.setResourcePath(d.path());
			e.markTestable();
		}
		else if ("POST".equals(method) && !bodyOwnerIds.isEmpty()) {
			e.setAction(EndpointAction.CREATE);
			e.setResourcePath(d.path());
			e.markTestable();
		}
		else if ("POST".equals(method) && !bodyObjectIds.isEmpty()) {
			e.setAction(EndpointAction.READ);
			e.setResourcePath(null);
			e.markTestable();
		}
		else {
			e.setAction("POST".equals(method) ? EndpointAction.CREATE : EndpointAction.OTHER);
			e.setResourcePath(d.path());
			e.markNotTestable("No object identifier");
		}
		return e;
	}

	/** A collection GET whose optional query identifier also selects a single object. */
	private static boolean isFilterableCollection(ApiEndpoint e, DiscoveredEndpoint d) {
		return e.getAction() == EndpointAction.LIST && e.getIdentifiers().stream()
				.anyMatch(i -> i.location() == IdentifierLocation.QUERY && i.role() == IdentifierRole.OBJECT_REFERENCE);
	}

	/** The by-identifier use of a filterable collection, tested as a separate READ operation. */
	private static ApiEndpoint queryReadVariant(Long targetId, DiscoveredEndpoint d, ApiEndpoint list) {
		ApiEndpoint e = new ApiEndpoint(targetId, d.method(), d.path());
		e.setOperationId(d.operationId() == null ? null : truncate(d.operationId() + "ByQuery", 200));
		e.setSummary(list.getSummary());
		e.setTags(list.getTags());
		e.setRequestBodyRequired(false);
		e.setReturnsCollection(true);
		e.setIdentifiers(list.getIdentifiers().stream()
				.filter(i -> i.location() == IdentifierLocation.QUERY && i.role() == IdentifierRole.OBJECT_REFERENCE)
				.toList());
		e.setAction(EndpointAction.READ);
		e.setResourcePath(list.getResourcePath());
		e.markTestable();
		return e;
	}

	private static boolean allOptional(DiscoveredEndpoint d, List<ObjectIdentifier> queryIds) {
		return queryIds.stream().allMatch(id -> d.parameters().stream()
				.noneMatch(p -> "query".equals(p.in()) && p.name().equals(id.name()) && p.required()));
	}

	private void applyExclusions(ApiEndpoint e, DiscoveredEndpoint d, Set<String> controlPrefixes) {
		for (String prefix : controlPrefixes) {
			if (d.path().startsWith(prefix)) {
				e.setExcluded(true, "Lab control endpoint (" + prefix + "*)");
				return;
			}
		}
	}

	/** Maps body references such as {@code studentId} to the collection they point to ({@code /api/students}). */
	private void resolveBodyReferenceResources(List<ApiEndpoint> endpoints) {
		Set<String> resources = new LinkedHashSet<>();
		endpoints.stream().filter(e -> e.getResourcePath() != null
				&& (e.getAction() == EndpointAction.READ || e.getAction() == EndpointAction.LIST))
				.forEach(e -> resources.add(e.getResourcePath()));

		for (ApiEndpoint e : endpoints) {
			if (e.getResourcePath() != null) {
				continue;
			}
			String resolved = null;
			for (ObjectIdentifier id : e.objectReferences()) {
				String stem = IdentifierClassifier.stem(id.name()).toLowerCase(Locale.ROOT);
				resolved = resources.stream().filter(r -> {
					String last = lastSegment(r).toLowerCase(Locale.ROOT);
					return last.equals(stem + "s") || last.equals(stem + "es") || last.equals(stem);
				}).findFirst().orElse(null);
				if (resolved != null) {
					break;
				}
			}
			if (resolved == null) {
				String parent = parentPath(e.getPath());
				resolved = resources.contains(parent) ? parent : e.getPath();
			}
			e.setResourcePath(resolved);
		}
	}

	private void propagateResourceHints(List<ApiEndpoint> endpoints, Map<ApiEndpoint, DiscoveredEndpoint> sources) {
		Map<String, ResourceHint> best = new HashMap<>();
		for (ApiEndpoint e : endpoints) {
			JsonNode schema = objectSchema(sources.get(e).responseSchema());
			ResourceHint hint = hintFrom(schema, e.getResourcePath());
			if (hint == null || e.getResourcePath() == null) {
				continue;
			}
			best.merge(e.getResourcePath(), hint, ResourceHint::better);
		}
		for (ApiEndpoint e : endpoints) {
			ResourceHint hint = best.get(e.getResourcePath());
			if (hint != null) {
				e.setOwnerField(hint.ownerField());
				e.setIdField(hint.idField());
				e.setUuidField(hint.uuidField());
				e.setHintSource(hint.source());
			}
		}
	}

	private ResourceHint hintFrom(JsonNode schema, String resourcePath) {
		if (schema == null) {
			return null;
		}
		JsonNode properties = schema.path("properties");
		JsonNode extension = schema.get(OWNERSHIP_EXTENSION);
		if (extension != null && extension.isObject()) {
			String owner = extension.path("ownerField").asString(null);
			String idField = null;
			String uuidField = null;
			for (JsonNode f : extension.path("identifierFields")) {
				String name = f.asString();
				boolean uuid = "uuid".equals(properties.path(name).path("format").asString(""))
						|| UUID_FIELD_CANDIDATES.contains(name);
				if (uuid && uuidField == null) {
					uuidField = name;
				}
				else if (!uuid && idField == null) {
					idField = name;
				}
			}
			return new ResourceHint(owner, idField, uuidField, OwnershipHintSource.SPEC_EXTENSION);
		}
		if (!properties.isObject() || properties.isEmpty()) {
			return null;
		}
		Set<String> names = new LinkedHashSet<>(properties.propertyNames());
		String owner = OWNER_FIELD_CANDIDATES.stream().filter(names::contains).findFirst().orElse(null);
		String idField = names.contains("id") ? "id" : null;
		if (idField == null && resourcePath != null) {
			String singular = singular(lastSegment(resourcePath));
			idField = names.stream().filter(n -> n.equalsIgnoreCase(singular + "Id")).findFirst().orElse(null);
		}
		String uuidField = names.stream()
				.filter(n -> !n.equals(owner) && ("uuid".equals(properties.path(n).path("format").asString(""))
						|| UUID_FIELD_CANDIDATES.contains(n)))
				.findFirst().orElse(null);
		if (owner == null && idField == null) {
			return null;
		}
		return new ResourceHint(owner, idField, uuidField, OwnershipHintSource.SCHEMA_HEURISTIC);
	}

	private static JsonNode objectSchema(JsonNode responseSchema) {
		if (responseSchema == null) {
			return null;
		}
		return "array".equals(responseSchema.path("type").asString("")) ? responseSchema.get("items") : responseSchema;
	}

	private static List<ObjectIdentifier> byLocation(List<ObjectIdentifier> ids, IdentifierLocation location) {
		return ids.stream().filter(i -> i.location() == location).toList();
	}

	static String prefixBefore(String path, String paramName) {
		int index = path.indexOf("/{" + paramName + "}");
		return index < 0 ? path : path.substring(0, index);
	}

	static String parentPath(String path) {
		int index = path.lastIndexOf('/');
		return index <= 0 ? path : path.substring(0, index);
	}

	static String lastSegment(String path) {
		int index = path.lastIndexOf('/');
		return index < 0 ? path : path.substring(index + 1);
	}

	static String singular(String segment) {
		if (segment.endsWith("ies")) {
			return segment.substring(0, segment.length() - 3) + "y";
		}
		if (segment.endsWith("s") && segment.length() > 1) {
			return segment.substring(0, segment.length() - 1);
		}
		return segment;
	}

	private static String truncate(String value, int max) {
		return value == null || value.length() <= max ? value : value.substring(0, max);
	}

	private record ResourceHint(String ownerField, String idField, String uuidField, OwnershipHintSource source) {

		ResourceHint better(ResourceHint other) {
			if (source != other.source) {
				return source == OwnershipHintSource.SPEC_EXTENSION ? this : other;
			}
			int mine = score();
			return other.score() > mine ? other : this;
		}

		private int score() {
			return (ownerField != null ? 2 : 0) + (idField != null ? 1 : 0) + (uuidField != null ? 1 : 0);
		}
	}
}
