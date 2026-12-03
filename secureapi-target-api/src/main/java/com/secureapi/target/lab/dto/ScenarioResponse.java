package com.secureapi.target.lab.dto;

import com.secureapi.target.authorization.AuthorizationMode;
import com.secureapi.target.authorization.DenialStyle;
import com.secureapi.target.authorization.ResourceAction;
import com.secureapi.target.authorization.Scenario;
import com.secureapi.target.authorization.ScenarioPreset;
import java.util.Map;

public record ScenarioResponse(ScenarioPreset preset, String description, DenialStyle denialStyle,
		Map<ResourceAction, AuthorizationMode> modes) {

	public static ScenarioResponse from(Scenario scenario) {
		return new ScenarioResponse(scenario.preset(), scenario.preset().description(), scenario.denialStyle(),
				scenario.modes());
	}
}
