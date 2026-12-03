package com.secureapi.scanner.experiment;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.experiment.dto.ExperimentScenario;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.node.ObjectNode;

/**
 * Ready-made scenario set for the bundled SecureAPI target: every preset with explicit 403
 * denials, plus the key presets with 404 denials and with "200 + error body" soft denials, which is
 * where status-code-based detection produces false positives.
 */
public final class LabScenarioCatalog {

	private static final List<String> PRESETS = List.of("SECURE", "FULLY_VULNERABLE", "VULNERABLE_LIST",
			"VULNERABLE_READ", "VULNERABLE_CREATE", "VULNERABLE_UPDATE", "VULNERABLE_PATCH", "VULNERABLE_DELETE",
			"SECURE_READ_VULNERABLE_WRITE", "MIXED");

	private static final List<String> ALTERNATE_DENIAL_PRESETS = List.of("SECURE", "VULNERABLE_READ", "MIXED");

	private LabScenarioCatalog() {
	}

	public static List<ExperimentScenario> secureApiLab() {
		List<ExperimentScenario> scenarios = new ArrayList<>();
		PRESETS.forEach(p -> scenarios.add(scenario(p, "FORBIDDEN")));
		for (String style : List.of("NOT_FOUND", "OK_WITH_ERROR_BODY")) {
			ALTERNATE_DENIAL_PRESETS.forEach(p -> scenarios.add(scenario(p, style)));
		}
		return scenarios;
	}

	public static ObjectNode defaultScenario() {
		return payload("SECURE", "FORBIDDEN");
	}

	private static ExperimentScenario scenario(String preset, String denialStyle) {
		return new ExperimentScenario(preset + " / " + denialStyle, payload(preset, denialStyle));
	}

	private static ObjectNode payload(String preset, String denialStyle) {
		ObjectNode node = Json.MAPPER.createObjectNode();
		node.put("preset", preset);
		node.put("denialStyle", denialStyle);
		return node;
	}
}
