package com.secureapi.scanner.discovery;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.identifier.FieldNames;
import com.secureapi.scanner.identifier.IdentifierClassifier;
import com.secureapi.scanner.spec.OwnershipHintSource;
import java.util.Collection;
import java.util.List;
import tools.jackson.databind.JsonNode;

/** Infers identifier and owner fields from actual response objects (no specification required). */
public final class FieldDetector {

	private FieldDetector() {
	}

	public static ResourceDescriptor detect(String resourcePath, List<JsonNode> objects) {
		if (objects.isEmpty()) {
			return new ResourceDescriptor(resourcePath, null, null, null, OwnershipHintSource.NONE);
		}
		JsonNode first = objects.get(0);
		Collection<String> names = first.propertyNames();
		String owner = FieldNames.OWNER_CANDIDATES.stream().filter(names::contains).findFirst().orElse(null);
		String id = names.contains("id") ? "id" : null;
		String uuid = FieldNames.UUID_CANDIDATES.stream().filter(names::contains).findFirst().orElse(null);
		if (uuid == null) {
			uuid = names.stream()
					.filter(n -> !n.equals(owner) && !n.equals("id"))
					.filter(n -> IdentifierClassifier.looksLikeUuid(Json.scalar(first.get(n))))
					.findFirst().orElse(null);
		}
		return new ResourceDescriptor(resourcePath, id, uuid, owner,
				owner != null ? OwnershipHintSource.SCHEMA_HEURISTIC : OwnershipHintSource.NONE);
	}

	public static ObservedObject read(ResourceDescriptor descriptor, JsonNode object) {
		return new ObservedObject(field(object, descriptor.idField()), field(object, descriptor.uuidField()),
				field(object, descriptor.ownerField()), object);
	}

	private static String field(JsonNode object, String name) {
		return name == null ? null : Json.scalar(Json.at(object, name));
	}
}
