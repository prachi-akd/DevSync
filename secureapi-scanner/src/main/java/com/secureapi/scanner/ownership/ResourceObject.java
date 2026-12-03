package com.secureapi.scanner.ownership;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/** One object of a resource collection as understood by the ownership analysis. */
public final class ResourceObject {

	private final String resourcePath;
	private final String id;
	private String uuid;
	private String ownerIdentity;
	private Long ownerAccountId;
	private OwnershipSource ownerSource;
	private boolean authoritativeGrants;
	private final Map<Long, Grant> grants = new LinkedHashMap<>();
	private final Set<Long> observedBy = new LinkedHashSet<>();
	private final Set<OwnershipSource> sources = EnumSet.noneOf(OwnershipSource.class);
	private JsonNode ownerView;

	public ResourceObject(String resourcePath, String id) {
		this.resourcePath = resourcePath;
		this.id = id;
	}

	void setOwner(String identity, Long accountId, OwnershipSource source) {
		boolean authoritative = source.isAuthoritative();
		if (ownerSource != null && ownerSource.isAuthoritative() && !authoritative) {
			return;
		}
		if (identity != null) {
			this.ownerIdentity = identity;
		}
		if (accountId != null) {
			this.ownerAccountId = accountId;
		}
		this.ownerSource = source;
		sources.add(source);
	}

	void putAuthoritativeGrant(Long accountId, AccessPermission permission, OwnershipSource source) {
		if (!authoritativeGrants) {
			grants.clear();
			authoritativeGrants = true;
		}
		grants.put(accountId, new Grant(permission, source));
		sources.add(source);
	}

	/** A higher-precedence authoritative source replaces whatever grants were known before. */
	void resetAuthoritativeGrants(OwnershipSource source) {
		grants.clear();
		authoritativeGrants = true;
		sources.add(source);
	}

	void putObservedGrant(Long accountId) {
		if (!authoritativeGrants) {
			grants.putIfAbsent(accountId, new Grant(null, OwnershipSource.RESPONSE));
		}
	}

	void addObservation(Long accountId) {
		observedBy.add(accountId);
		sources.add(OwnershipSource.RESPONSE);
	}

	void setUuid(String uuid) {
		if (uuid != null) {
			this.uuid = uuid;
		}
	}

	void setOwnerView(JsonNode ownerView) {
		this.ownerView = ownerView;
	}

	public boolean hasKnownOwner() {
		return ownerAccountId != null || ownerIdentity != null;
	}

	public String resourcePath() {
		return resourcePath;
	}

	public String id() {
		return id;
	}

	public String uuid() {
		return uuid;
	}

	public String ownerIdentity() {
		return ownerIdentity;
	}

	public Long ownerAccountId() {
		return ownerAccountId;
	}

	public OwnershipSource ownerSource() {
		return ownerSource;
	}

	public boolean authoritativeGrants() {
		return authoritativeGrants;
	}

	public Map<Long, Grant> grants() {
		return grants;
	}

	public Set<Long> observedBy() {
		return observedBy;
	}

	public Set<OwnershipSource> sources() {
		return sources;
	}

	public JsonNode ownerView() {
		return ownerView;
	}
}
