package com.secureapi.target.lab.dto;

import com.secureapi.target.authorization.AuthorizationMode;
import com.secureapi.target.authorization.DenialStyle;
import com.secureapi.target.authorization.ResourceAction;
import com.secureapi.target.authorization.ScenarioPreset;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record ScenarioUpdateRequest(
		@NotNull ScenarioPreset preset,
		@Schema(description = "Defaults to FORBIDDEN") DenialStyle denialStyle,
		@Schema(description = "Per-action modes applied on top of the preset") Map<ResourceAction, AuthorizationMode> overrides) {

	public DenialStyle denialStyleOrDefault() {
		return denialStyle == null ? DenialStyle.FORBIDDEN : denialStyle;
	}

	public Map<ResourceAction, AuthorizationMode> overridesOrEmpty() {
		return overrides == null ? Map.of() : overrides;
	}
}
