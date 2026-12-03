package com.secureapi.target.authorization;

import static com.secureapi.target.authorization.ResourceAction.CREATE;
import static com.secureapi.target.authorization.ResourceAction.DELETE;
import static com.secureapi.target.authorization.ResourceAction.LIST;
import static com.secureapi.target.authorization.ResourceAction.PATCH;
import static com.secureapi.target.authorization.ResourceAction.READ;
import static com.secureapi.target.authorization.ResourceAction.UPDATE;

import java.util.EnumSet;
import java.util.Set;

public enum ScenarioPreset {

	SECURE("All object-level checks enforced", EnumSet.noneOf(ResourceAction.class)),
	FULLY_VULNERABLE("No object-level checks on any operation", EnumSet.allOf(ResourceAction.class)),
	VULNERABLE_LIST("Collection endpoint returns every student", EnumSet.of(LIST)),
	VULNERABLE_READ("Unauthorized GET of another user's student", EnumSet.of(READ)),
	VULNERABLE_CREATE("POST accepts an arbitrary ownerId", EnumSet.of(CREATE)),
	VULNERABLE_UPDATE("Unauthorized PUT modification", EnumSet.of(UPDATE)),
	VULNERABLE_PATCH("Unauthorized PATCH modification", EnumSet.of(PATCH)),
	VULNERABLE_DELETE("Unauthorized DELETE", EnumSet.of(DELETE)),
	SECURE_READ_VULNERABLE_WRITE("GET is secure but PUT, PATCH and DELETE are not", EnumSet.of(UPDATE, PATCH, DELETE)),
	MIXED("GET and PATCH vulnerable, PUT and DELETE secure", EnumSet.of(READ, PATCH));

	private final String description;
	private final Set<ResourceAction> vulnerableActions;

	ScenarioPreset(String description, Set<ResourceAction> vulnerableActions) {
		this.description = description;
		this.vulnerableActions = vulnerableActions;
	}

	public String description() {
		return description;
	}

	public AuthorizationMode modeFor(ResourceAction action) {
		return vulnerableActions.contains(action) ? AuthorizationMode.VULNERABLE : AuthorizationMode.SECURE;
	}
}
