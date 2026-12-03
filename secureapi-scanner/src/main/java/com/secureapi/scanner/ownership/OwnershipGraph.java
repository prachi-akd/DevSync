package com.secureapi.scanner.ownership;

import com.secureapi.scanner.account.AccountSession;
import com.secureapi.scanner.spec.EndpointAction;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Who owns which object and who else may access it. This is what lets the ownership-aware scanner
 * test only genuinely unauthorized combinations and judge results against expected authorization.
 */
public final class OwnershipGraph {

	private final Map<String, Map<String, ResourceObject>> objects = new LinkedHashMap<>();
	private final Map<String, ResourceObject> byUuid = new HashMap<>();
	private final Map<String, Long> accountByIdentity = new HashMap<>();
	private final Set<OwnershipSource> enabledSources;
	private final List<String> notes = new ArrayList<>();

	public OwnershipGraph(Set<OwnershipSource> enabledSources, Collection<AccountSession> sessions) {
		this.enabledSources = enabledSources.isEmpty() ? EnumSet.noneOf(OwnershipSource.class)
				: EnumSet.copyOf(enabledSources);
		sessions.stream().filter(s -> s.identity() != null)
				.forEach(s -> accountByIdentity.put(s.identity(), s.accountId()));
	}

	public ResourceObject getOrCreate(String resourcePath, String id) {
		return objects.computeIfAbsent(resourcePath, r -> new LinkedHashMap<>())
				.computeIfAbsent(id, i -> new ResourceObject(resourcePath, i));
	}

	void indexUuid(ResourceObject object, String uuid) {
		if (uuid != null) {
			object.setUuid(uuid);
			byUuid.put(uuid, object);
		}
	}

	public Optional<ResourceObject> find(String resourcePath, String idOrUuid) {
		if (idOrUuid == null) {
			return Optional.empty();
		}
		ResourceObject direct = objects.getOrDefault(resourcePath, Map.of()).get(idOrUuid);
		if (direct != null) {
			return Optional.of(direct);
		}
		ResourceObject viaUuid = byUuid.get(idOrUuid);
		return viaUuid != null && viaUuid.resourcePath().equals(resourcePath) ? Optional.of(viaUuid) : Optional.empty();
	}

	public Collection<ResourceObject> objects(String resourcePath) {
		return objects.getOrDefault(resourcePath, Map.of()).values();
	}

	public Map<String, Map<String, ResourceObject>> all() {
		return objects;
	}

	public Optional<Long> accountForIdentity(String identity) {
		return Optional.ofNullable(identity == null ? null : accountByIdentity.get(identity));
	}

	/** Expected authorization of {@code attacker} performing {@code action} on {@code object}. */
	public AccessDecision decide(AccountSession attacker, ResourceObject object, EndpointAction action) {
		if (isOwner(attacker, object)) {
			return AccessDecision.LEGITIMATE;
		}
		Grant grant = object.grants().get(attacker.accountId());
		if (grant != null) {
			if (grant.isObservedOnly()) {
				return action == EndpointAction.READ || action == EndpointAction.LIST ? AccessDecision.LEGITIMATE
						: AccessDecision.UNKNOWN;
			}
			return grant.permission().allows(action) ? AccessDecision.LEGITIMATE : AccessDecision.NOT_LEGITIMATE;
		}
		return object.hasKnownOwner() ? AccessDecision.NOT_LEGITIMATE : AccessDecision.UNKNOWN;
	}

	public boolean isOwner(AccountSession account, ResourceObject object) {
		if (object.ownerAccountId() != null) {
			return object.ownerAccountId().equals(account.accountId());
		}
		return object.ownerIdentity() != null && object.ownerIdentity().equals(account.identity());
	}

	public Set<OwnershipSource> enabledSources() {
		return enabledSources;
	}

	public boolean uses(OwnershipSource source) {
		return enabledSources.contains(source);
	}

	public void note(String message) {
		notes.add(message);
	}

	public List<String> notes() {
		return notes;
	}

	public int objectCount() {
		return objects.values().stream().mapToInt(Map::size).sum();
	}
}
