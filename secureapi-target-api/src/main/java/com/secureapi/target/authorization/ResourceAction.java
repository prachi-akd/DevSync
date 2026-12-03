package com.secureapi.target.authorization;

/**
 * Object-level operations on the student resource. Each action has an independently configurable
 * authorization mode so experiments can isolate per-operation BOLA behaviour.
 */
public enum ResourceAction {

	LIST("GET", "/api/students"),
	READ("GET", "/api/students/{id}"),
	CREATE("POST", "/api/students"),
	UPDATE("PUT", "/api/students/{id}"),
	PATCH("PATCH", "/api/students/{id}"),
	DELETE("DELETE", "/api/students/{id}");

	private final String httpMethod;
	private final String pathTemplate;

	ResourceAction(String httpMethod, String pathTemplate) {
		this.httpMethod = httpMethod;
		this.pathTemplate = pathTemplate;
	}

	public String httpMethod() {
		return httpMethod;
	}

	public String pathTemplate() {
		return pathTemplate;
	}
}
