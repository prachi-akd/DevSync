package com.secureapi.scanner.ownership;

import com.secureapi.scanner.account.AccountSession;
import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.discovery.FieldDetector;
import com.secureapi.scanner.discovery.ObservedObject;
import com.secureapi.scanner.discovery.Observations;
import com.secureapi.scanner.discovery.ResourceDescriptor;
import com.secureapi.scanner.ownership.declaration.GrantDeclaration;
import com.secureapi.scanner.ownership.declaration.OwnershipDeclaration;
import com.secureapi.scanner.ownership.declaration.OwnershipDeclarationRepository;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Builds the ownership graph by hybrid analysis. Sources are applied in increasing precedence:
 * <ol>
 * <li>{@code SPECIFICATION} – which field names identify owners and alternate IDs;</li>
 * <li>{@code RESPONSE} – owner field values and who could see which object;</li>
 * <li>{@code TARGET_METADATA} – owners and grants published by the target (authoritative);</li>
 * <li>{@code USER_PROVIDED} – the researcher's declarations (authoritative, highest precedence).</li>
 * </ol>
 */
@Component
public class OwnershipAnalyzer {

	private final OwnershipDeclarationRepository declarations;

	public OwnershipAnalyzer(OwnershipDeclarationRepository declarations) {
		this.declarations = declarations;
	}

	/**
	 * @param targetMetadata the target's ownership metadata document, or {@code null} if unavailable
	 */
	public OwnershipGraph analyze(Long targetId, List<AccountSession> sessions, Observations observations,
			JsonNode targetMetadata, Set<OwnershipSource> sources, boolean trustObservedAccess) {
		OwnershipGraph graph = new OwnershipGraph(sources, sessions);
		Map<String, Map<Long, Set<String>>> visibility = applyObservations(graph, observations);
		if (graph.uses(OwnershipSource.TARGET_METADATA)) {
			if (targetMetadata != null) {
				applyTargetMetadata(graph, targetMetadata);
			}
			else {
				graph.note("Target metadata source enabled but the target publishes no ownership metadata");
			}
		}
		if (graph.uses(OwnershipSource.USER_PROVIDED)) {
			applyDeclarations(graph, sessions, declarations.findAllByTargetIdOrderByResourcePathAscObjectIdAsc(targetId));
		}
		if (graph.uses(OwnershipSource.RESPONSE) && trustObservedAccess) {
			applyObservedAccess(graph, visibility);
		}
		return graph;
	}

	private Map<String, Map<Long, Set<String>>> applyObservations(OwnershipGraph graph, Observations observations) {
		Map<String, Map<Long, Set<String>>> visibility = new LinkedHashMap<>();
		boolean useSpec = graph.uses(OwnershipSource.SPECIFICATION);
		boolean useResponse = graph.uses(OwnershipSource.RESPONSE);
		observations.all().forEach((resource, byAccount) -> {
			Optional<ResourceDescriptor> descriptor = useSpec ? observations.descriptor(resource)
					: observations.detectedDescriptor(resource);
			if (descriptor.isEmpty()) {
				return;
			}
			if (useResponse && descriptor.get().ownerField() == null) {
				graph.note("No owner field known for " + resource + "; owners must come from other sources");
			}
			byAccount.forEach((accountId, objects) -> {
				for (ObservedObject raw : objects) {
					ObservedObject o = FieldDetector.read(descriptor.get(), raw.body());
					if (o.id() == null) {
						continue;
					}
					ResourceObject object = graph.getOrCreate(resource, o.id());
					graph.indexUuid(object, o.uuid());
					visibility.computeIfAbsent(resource, r -> new HashMap<>())
							.computeIfAbsent(accountId, a -> new HashSet<>()).add(o.id());
					if (!useResponse) {
						continue;
					}
					object.addObservation(accountId);
					if (o.ownerIdentity() != null) {
						object.setOwner(o.ownerIdentity(), graph.accountForIdentity(o.ownerIdentity()).orElse(null),
								OwnershipSource.RESPONSE);
					}
					boolean ownerView = graph.accountForIdentity(o.ownerIdentity()).map(accountId::equals).orElse(false);
					if (ownerView || object.ownerView() == null) {
						object.setOwnerView(raw.body());
					}
				}
			});
		});
		return visibility;
	}

	/** Reads the lab metadata format: {@code resources[{pathTemplate, id, publicId, ownerId, sharedWith}]}. */
	private void applyTargetMetadata(OwnershipGraph graph, JsonNode metadata) {
		JsonNode resources = metadata.path("resources");
		if (!resources.isArray()) {
			graph.note("Target metadata has no 'resources' array; ignored");
			return;
		}
		for (JsonNode r : resources) {
			String resource = resourceOf(Json.scalar(r.get("pathTemplate")));
			String id = Json.scalar(r.get("id"));
			if (resource == null || id == null) {
				continue;
			}
			ResourceObject object = graph.getOrCreate(resource, id);
			graph.indexUuid(object, Json.scalar(r.get("publicId")));
			String owner = Json.scalar(r.get("ownerId"));
			if (owner != null) {
				object.setOwner(owner, graph.accountForIdentity(owner).orElse(null), OwnershipSource.TARGET_METADATA);
			}
			object.resetAuthoritativeGrants(OwnershipSource.TARGET_METADATA);
			for (JsonNode share : r.path("sharedWith")) {
				Optional<Long> account = graph.accountForIdentity(Json.scalar(share.get("userId")));
				AccessPermission permission = AccessPermission.parse(Json.scalar(share.get("permission")));
				if (account.isPresent() && permission != null) {
					object.putAuthoritativeGrant(account.get(), permission, OwnershipSource.TARGET_METADATA);
				}
			}
		}
	}

	private void applyDeclarations(OwnershipGraph graph, List<AccountSession> sessions,
			List<OwnershipDeclaration> declared) {
		Map<Long, String> identityByAccount = new HashMap<>();
		sessions.forEach(s -> {
			if (s.identity() != null) {
				identityByAccount.put(s.accountId(), s.identity());
			}
		});
		for (OwnershipDeclaration d : declared) {
			ResourceObject object = graph.find(d.getResourcePath(), d.getObjectId())
					.orElseGet(() -> graph.getOrCreate(d.getResourcePath(), d.getObjectId()));
			if (d.getOwnerAccountId() != null) {
				object.setOwner(identityByAccount.get(d.getOwnerAccountId()), d.getOwnerAccountId(),
						OwnershipSource.USER_PROVIDED);
			}
			object.resetAuthoritativeGrants(OwnershipSource.USER_PROVIDED);
			for (GrantDeclaration g : d.getGrants()) {
				object.putAuthoritativeGrant(g.accountId(), g.permission(), OwnershipSource.USER_PROVIDED);
			}
		}
	}

	/**
	 * Foreign objects an account could list are taken as shared with it, except for accounts whose
	 * view equals the union of all views: that pattern indicates an over-exposing collection, not
	 * sharing, and trusting it would hide the very vulnerability being tested.
	 */
	private void applyObservedAccess(OwnershipGraph graph, Map<String, Map<Long, Set<String>>> visibility) {
		visibility.forEach((resource, byAccount) -> {
			Set<String> union = new HashSet<>();
			byAccount.values().forEach(union::addAll);
			Set<Long> overExposed = new HashSet<>();
			byAccount.forEach((accountId, seen) -> {
				long foreign = seen.stream()
						.map(id -> graph.find(resource, id).orElse(null))
						.filter(o -> o != null && o.hasKnownOwner() && !accountId.equals(o.ownerAccountId()))
						.count();
				if (byAccount.size() > 1 && seen.equals(union) && foreign > 0) {
					overExposed.add(accountId);
				}
			});
			if (!overExposed.isEmpty()) {
				graph.note("Accounts " + overExposed + " see every object of " + resource
						+ "; their foreign observations are not treated as sharing");
			}
			byAccount.forEach((accountId, seen) -> {
				if (overExposed.contains(accountId)) {
					return;
				}
				for (String id : seen) {
					graph.find(resource, id).ifPresent(o -> {
						if (o.hasKnownOwner() && !accountId.equals(o.ownerAccountId())) {
							o.putObservedGrant(accountId);
						}
					});
				}
			});
		});
	}

	/** {@code /api/students/{id}} → {@code /api/students}. */
	static String resourceOf(String pathTemplate) {
		if (pathTemplate == null) {
			return null;
		}
		String path = pathTemplate.strip();
		int brace = path.indexOf('{');
		if (brace >= 0) {
			path = path.substring(0, brace);
		}
		while (path.endsWith("/") && path.length() > 1) {
			path = path.substring(0, path.length() - 1);
		}
		return path.isEmpty() ? null : path;
	}

	public static Map<String, Object> summarize(OwnershipGraph graph) {
		Map<String, Object> summary = new LinkedHashMap<>();
		summary.put("enabledSources", graph.enabledSources());
		summary.put("objects", graph.objectCount());
		Map<String, Integer> owners = new LinkedHashMap<>();
		int withOwner = 0;
		int grants = 0;
		for (Map<String, ResourceObject> byId : graph.all().values()) {
			for (ResourceObject o : byId.values()) {
				if (o.hasKnownOwner()) {
					withOwner++;
					owners.merge(String.valueOf(o.ownerSource()), 1, Integer::sum);
				}
				grants += o.grants().size();
			}
		}
		summary.put("objectsWithKnownOwner", withOwner);
		summary.put("ownerSources", owners);
		summary.put("grants", grants);
		summary.put("resources", graph.all().keySet());
		summary.put("notes", graph.notes());
		return summary;
	}
}
