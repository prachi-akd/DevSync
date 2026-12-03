package com.secureapi.scanner.finding;

import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.finding.dto.FindingDetailResponse;
import com.secureapi.scanner.finding.dto.FindingResponse;
import com.secureapi.scanner.finding.dto.FindingReviewRequest;
import com.secureapi.scanner.scan.ScanApproach;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/findings")
@Tag(name = "Findings", description = "Reported BOLA vulnerabilities")
public class FindingController {

	private final FindingService service;

	public FindingController(FindingService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "List findings, optionally filtered")
	public List<FindingResponse> list(CurrentUser user, @RequestParam(required = false) Long scanId,
			@RequestParam(required = false) ScanApproach approach, @RequestParam(required = false) Severity severity,
			@RequestParam(required = false) ReviewStatus reviewStatus) {
		return service.list(user, scanId, approach, severity, reviewStatus);
	}

	@GetMapping("/{findingId}")
	@Operation(summary = "Finding details with redacted evidence and remediation")
	public FindingDetailResponse get(CurrentUser user, @PathVariable Long findingId) {
		return service.get(user, findingId);
	}

	@PatchMapping("/{findingId}")
	@Operation(summary = "Record a manual review decision")
	public FindingDetailResponse review(CurrentUser user, @PathVariable Long findingId,
			@Valid @RequestBody FindingReviewRequest request) {
		return service.review(user, findingId, request);
	}
}
