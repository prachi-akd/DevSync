package com.secureapi.scanner.discovery;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What every test account could see in every collection, plus the descriptors used to read it. */
public final class Observations {

	private final Map<String, ResourceDescriptor> descriptors = new LinkedHashMap<>();
	private final Map<String, ResourceDescriptor> detectedDescriptors = new LinkedHashMap<>();
	private final Map<String, Map<Long, List<ObservedObject>>> seen = new LinkedHashMap<>();
	private final Map<String, String> idByUuid = new HashMap<>();
	private final Map<String, Map<String, ObservedObject>> sampleById = new HashMap<>();

	public void putDescriptor(ResourceDescriptor descriptor) {
		descriptors.put(descriptor.resourcePath(), descriptor);
	}

	public Optional<ResourceDescriptor> descriptor(String resourcePath) {
		return Optional.ofNullable(descriptors.get(resourcePath));
	}

	/** Descriptor inferred from response data alone, ignoring any specification hints. */
	public void putDetectedDescriptor(ResourceDescriptor descriptor) {
		detectedDescriptors.put(descriptor.resourcePath(), descriptor);
	}

	public Optional<ResourceDescriptor> detectedDescriptor(String resourcePath) {
		return Optional.ofNullable(detectedDescriptors.get(resourcePath));
	}

	public Collection<ResourceDescriptor> descriptors() {
		return descriptors.values();
	}

	public void record(String resourcePath, Long accountId, List<ObservedObject> objects) {
		seen.computeIfAbsent(resourcePath, r -> new LinkedHashMap<>()).put(accountId, objects);
		for (ObservedObject o : objects) {
			if (o.uuid() != null && o.id() != null) {
				idByUuid.put(o.uuid(), o.id());
			}
			if (o.id() != null) {
				sampleById.computeIfAbsent(resourcePath, r -> new HashMap<>()).putIfAbsent(o.id(), o);
			}
		}
	}

	public List<ObservedObject> seenBy(String resourcePath, Long accountId) {
		return seen.getOrDefault(resourcePath, Map.of()).getOrDefault(accountId, List.of());
	}

	public Map<String, Map<Long, List<ObservedObject>>> all() {
		return seen;
	}

	/** Canonical (integer) id for an identifier value: UUIDs are mapped back when known. */
	public String canonicalId(String value) {
		return value == null ? null : idByUuid.getOrDefault(value, value);
	}

	public Optional<ObservedObject> sample(String resourcePath, String id) {
		return Optional.ofNullable(sampleById.getOrDefault(resourcePath, Map.of()).get(id));
	}

	public Optional<ObservedObject> anySample(String resourcePath) {
		return sampleById.getOrDefault(resourcePath, Map.of()).values().stream().findFirst();
	}

	public void indexUuid(String uuid, String id) {
		if (uuid != null && id != null) {
			idByUuid.putIfAbsent(uuid, id);
		}
	}
}
