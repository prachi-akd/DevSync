package com.secureapi.scanner.evaluation;

import com.secureapi.scanner.spec.EndpointAction;

/**
 * Unit of evaluation: "user U can perform action A on object O without authorization". Collection
 * exposure and owner assignment are evaluated per user, with {@link #ANY_OBJECT}.
 */
public record EvaluationKey(String username, String objectId, EndpointAction action) {

	public static final String ANY_OBJECT = "*";

	public static EvaluationKey of(String username, String objectId, EndpointAction action) {
		boolean perUser = action == EndpointAction.LIST || action == EndpointAction.CREATE;
		return new EvaluationKey(username, perUser ? ANY_OBJECT : objectId, action);
	}

	@Override
	public String toString() {
		return username + " " + action + " " + objectId;
	}
}
