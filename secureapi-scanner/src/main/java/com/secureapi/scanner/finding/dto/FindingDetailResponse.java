package com.secureapi.scanner.finding.dto;

import com.secureapi.scanner.finding.Finding;
import java.util.Arrays;
import java.util.List;

/** A finding with its (already redacted) evidence. */
public record FindingDetailResponse(FindingResponse summary, String description, String resourcePath,
		String identifier, String identifierValue, List<String> exposedObjectIds, String requestEvidence,
		String responseEvidence, String verificationMethod, String verificationEvidence, String remediation,
		String reviewNote, Long testCaseId) {

	public static FindingDetailResponse from(Finding f) {
		List<String> exposed = f.getExposedObjectIds() == null ? List.of()
				: Arrays.asList(f.getExposedObjectIds().split(","));
		return new FindingDetailResponse(FindingResponse.from(f), f.getDescription(), f.getResourcePath(),
				f.getIdentifier(), f.getIdentifierValue(), exposed, f.getRequestEvidence(), f.getResponseEvidence(),
				f.getVerificationMethod(), f.getVerificationEvidence(), f.getRemediation(), f.getReviewNote(),
				f.getTestCaseId());
	}
}
