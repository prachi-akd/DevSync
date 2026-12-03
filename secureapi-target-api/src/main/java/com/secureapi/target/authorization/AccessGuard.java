package com.secureapi.target.authorization;

import com.secureapi.target.auth.CurrentUser;
import com.secureapi.target.common.ObjectAccessDeniedException;
import com.secureapi.target.student.Student;
import org.springframework.stereotype.Component;

/**
 * Enforcement point used by the services. In VULNERABLE mode the ownership check is skipped
 * entirely, reproducing the classic BOLA flaw where only authentication is verified.
 */
@Component
public class AccessGuard {

	private final ScenarioRegistry scenarios;
	private final OwnershipPolicy policy;

	public AccessGuard(ScenarioRegistry scenarios, OwnershipPolicy policy) {
		this.scenarios = scenarios;
		this.policy = policy;
	}

	public void checkObjectAccess(CurrentUser user, Student student, ResourceAction action) {
		if (scenarios.current().isVulnerable(action)) {
			return;
		}
		if (!policy.isLegitimate(user, student, action)) {
			throw new ObjectAccessDeniedException(action);
		}
	}

	public void checkOwnerAssignment(CurrentUser user, Long requestedOwnerId) {
		if (scenarios.current().isVulnerable(ResourceAction.CREATE)) {
			return;
		}
		if (!policy.isLegitimateOwnerAssignment(user, requestedOwnerId)) {
			throw new ObjectAccessDeniedException(ResourceAction.CREATE);
		}
	}

	public boolean canListAllStudents(CurrentUser user) {
		return user.isAdmin() || scenarios.current().isVulnerable(ResourceAction.LIST);
	}
}
