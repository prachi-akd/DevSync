package com.secureapi.scanner.finding.dto;

import com.secureapi.scanner.engine.test.Confidence;
import com.secureapi.scanner.finding.Finding;
import com.secureapi.scanner.finding.GroundTruthClassification;
import com.secureapi.scanner.finding.ReviewStatus;
import com.secureapi.scanner.finding.Severity;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.spec.EndpointAction;
import java.time.Instant;

public record FindingResponse(Long id, Long scanId, Long runId, Long targetId, ScanApproach approach, String method,
		String path, EndpointAction action, Severity severity, Confidence confidence, String title, String objectId,
		String attacker, String victim, GroundTruthClassification groundTruth, ReviewStatus reviewStatus,
		Instant createdAt) {

	public static FindingResponse from(Finding f) {
		return new FindingResponse(f.getId(), f.getScanId(), f.getRunId(), f.getTargetId(), f.getApproach(),
				f.getMethod(), f.getPath(), f.getAction(), f.getSeverity(), f.getConfidence(), f.getTitle(),
				f.getObjectId(), f.getAttackerLabel(), f.getVictimLabel(), f.getGroundTruth(), f.getReviewStatus(),
				f.getCreatedAt());
	}
}
