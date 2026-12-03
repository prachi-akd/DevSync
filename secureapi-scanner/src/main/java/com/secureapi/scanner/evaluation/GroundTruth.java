package com.secureapi.scanner.evaluation;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.spec.EndpointAction;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * Parsed ground truth: for each evaluation key, whether it is a real vulnerability. Accepts the lab
 * format ({@code objectAccess}, {@code listExposure}, {@code ownerAssignment}); the object id field
 * may be named {@code objectId}, {@code resourceId} or {@code studentId}.
 */
public final class GroundTruth {

	private final Map<EvaluationKey, Boolean> vulnerable = new LinkedHashMap<>();
	private final String scenario;

	private GroundTruth(String scenario) {
		this.scenario = scenario;
	}

	public static GroundTruth parse(JsonNode document, Set<String> usernames, Set<EndpointAction> actions) {
		JsonNode scenarioNode = document.path("scenario");
		String scenario = Json.scalar(scenarioNode.get("preset"));
		if (scenario == null) {
			scenario = Json.scalar(scenarioNode);
		}
		String denialStyle = Json.scalar(scenarioNode.get("denialStyle"));
		if (scenario != null && denialStyle != null) {
			scenario = scenario + " / " + denialStyle;
		}
		GroundTruth gt = new GroundTruth(scenario);
		for (JsonNode e : document.path("objectAccess")) {
			String user = Json.scalar(e.get("username"));
			EndpointAction action = action(Json.scalar(e.get("action")));
			String objectId = firstScalar(e, "objectId", "resourceId", "studentId");
			if (user != null && usernames.contains(user) && action != null && actions.contains(action)
					&& objectId != null) {
				gt.vulnerable.merge(EvaluationKey.of(user, objectId, action), e.path("vulnerable").asBoolean(false),
						Boolean::logicalOr);
			}
		}
		perUser(gt, document.path("listExposure"), EndpointAction.LIST, usernames, actions);
		perUser(gt, document.path("ownerAssignment"), EndpointAction.CREATE, usernames, actions);
		return gt;
	}

	private static void perUser(GroundTruth gt, JsonNode entries, EndpointAction action, Set<String> usernames,
			Set<EndpointAction> actions) {
		if (!actions.contains(action)) {
			return;
		}
		for (JsonNode e : entries) {
			String user = Json.scalar(e.get("username"));
			if (user != null && usernames.contains(user)) {
				gt.vulnerable.put(EvaluationKey.of(user, null, action), e.path("vulnerable").asBoolean(false));
			}
		}
	}

	private static String firstScalar(JsonNode node, String... names) {
		for (String name : names) {
			String value = Json.scalar(node.get(name));
			if (value != null) {
				return value;
			}
		}
		return null;
	}

	private static EndpointAction action(String name) {
		if (name == null) {
			return null;
		}
		try {
			return EndpointAction.valueOf(name.toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException ex) {
			return null;
		}
	}

	public Map<EvaluationKey, Boolean> entries() {
		return vulnerable;
	}

	public boolean isVulnerable(EvaluationKey key) {
		return vulnerable.getOrDefault(key, false);
	}

	public boolean contains(EvaluationKey key) {
		return vulnerable.containsKey(key);
	}

	public String scenario() {
		return scenario;
	}
}
