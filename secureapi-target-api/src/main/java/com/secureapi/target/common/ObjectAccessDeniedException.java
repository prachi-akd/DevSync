package com.secureapi.target.common;

import com.secureapi.target.authorization.ResourceAction;

/** Object-level denial; rendered according to the active {@code DenialStyle}. */
public class ObjectAccessDeniedException extends RuntimeException {

	private final ResourceAction action;

	public ObjectAccessDeniedException(ResourceAction action) {
		super("You are not allowed to perform " + action + " on this resource");
		this.action = action;
	}

	public ResourceAction getAction() {
		return action;
	}
}
