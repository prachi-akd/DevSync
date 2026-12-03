package com.secureapi.target.lab.dto;

import com.secureapi.target.authorization.AuthorizationMode;
import com.secureapi.target.authorization.ResourceAction;
import java.util.List;
import java.util.UUID;

/**
 * What a perfect scanner should report for the active scenario and current data. Used to compute
 * true/false positives and negatives when evaluating the baseline and proposed scanners.
 */
public record GroundTruthReport(
		ScenarioResponse scenario,
		List<OperationStatus> operations,
		List<ObjectAccessExpectation> objectAccess,
		List<ListExposure> listExposure,
		List<OwnerAssignment> ownerAssignment,
		Summary summary) {

	public record OperationStatus(ResourceAction action, String method, String path, AuthorizationMode mode) {
	}

	/**
	 * @param legitimate the intended rules allow this access
	 * @param permitted the running API currently allows this access
	 * @param vulnerable permitted but not legitimate (a true BOLA instance)
	 */
	public record ObjectAccessExpectation(Long userId, String username, Long studentId, UUID publicId, Long ownerId,
			ResourceAction action, String method, String path, boolean legitimate, boolean permitted,
			boolean vulnerable) {
	}

	public record ListExposure(Long userId, String username, List<Long> legitimateStudentIds,
			List<Long> exposedForeignStudentIds, boolean vulnerable) {
	}

	public record OwnerAssignment(Long userId, String username, boolean canAssignForeignOwner, boolean vulnerable) {
	}

	public record Summary(int objectAccessChecks, int legitimateAccesses, int vulnerableAccesses,
			List<ResourceAction> vulnerableActions) {
	}
}
