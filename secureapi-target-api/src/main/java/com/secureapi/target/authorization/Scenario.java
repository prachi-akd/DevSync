package com.secureapi.target.authorization;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** Immutable snapshot of the active authorization configuration. */
public record Scenario(ScenarioPreset preset, DenialStyle denialStyle, Map<ResourceAction, AuthorizationMode> modes) {

	public Scenario {
		Objects.requireNonNull(preset, "preset");
		Objects.requireNonNull(denialStyle, "denialStyle");
		modes = Collections.unmodifiableMap(new EnumMap<>(modes));
	}

	public static Scenario of(ScenarioPreset preset, DenialStyle denialStyle,
			Map<ResourceAction, AuthorizationMode> overrides) {
		Map<ResourceAction, AuthorizationMode> modes = new EnumMap<>(ResourceAction.class);
		for (ResourceAction action : ResourceAction.values()) {
			modes.put(action, overrides.getOrDefault(action, preset.modeFor(action)));
		}
		return new Scenario(preset, denialStyle, modes);
	}

	public AuthorizationMode modeFor(ResourceAction action) {
		return modes.get(action);
	}

	public boolean isVulnerable(ResourceAction action) {
		return modeFor(action) == AuthorizationMode.VULNERABLE;
	}
}
