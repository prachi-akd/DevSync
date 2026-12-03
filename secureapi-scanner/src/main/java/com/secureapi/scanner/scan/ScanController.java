package com.secureapi.scanner.scan;

import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.common.PageResponse;
import com.secureapi.scanner.scan.dto.ComparisonResponse;
import com.secureapi.scanner.scan.dto.ScanRequest;
import com.secureapi.scanner.scan.dto.ScanResponse;
import com.secureapi.scanner.scan.dto.TestCaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/scans")
@Tag(name = "Scans", description = "Run and inspect BOLA scans")
public class ScanController {

	private final ScanService service;

	public ScanController(ScanService service) {
		this.service = service;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.ACCEPTED)
	@Operation(summary = "Queue a scan", description = "BASELINE, OWNERSHIP_AWARE, or COMPARATIVE (both, sequentially)")
	public ScanResponse create(CurrentUser user, @Valid @RequestBody ScanRequest request) {
		return service.create(user, request);
	}

	@GetMapping
	@Operation(summary = "Scan history")
	public List<ScanResponse> list(CurrentUser user, @RequestParam(required = false) Long targetId) {
		return service.list(user, targetId);
	}

	@GetMapping("/{scanId}")
	@Operation(summary = "Scan status, progress and per-approach results")
	public ScanResponse get(CurrentUser user, @PathVariable Long scanId) {
		return service.get(user, scanId);
	}

	@PostMapping("/{scanId}/cancel")
	@Operation(summary = "Cancel a queued or running scan")
	public ScanResponse cancel(CurrentUser user, @PathVariable Long scanId) {
		return service.cancel(user, scanId);
	}

	@DeleteMapping("/{scanId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Delete a finished scan with its tests and findings")
	public void delete(CurrentUser user, @PathVariable Long scanId) {
		service.delete(user, scanId);
	}

	@GetMapping("/{scanId}/runs/{runId}/tests")
	@Operation(summary = "Executed test cases of one approach run")
	public PageResponse<TestCaseResponse> tests(CurrentUser user, @PathVariable Long scanId, @PathVariable Long runId,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "100") int size) {
		return PageResponse.of(service.testCases(user, scanId, runId, Math.max(0, page), Math.max(1, size)));
	}

	@GetMapping("/{scanId}/comparison")
	@Operation(summary = "Baseline vs. ownership-aware metrics of a comparative scan")
	public ComparisonResponse comparison(CurrentUser user, @PathVariable Long scanId) {
		return service.comparison(user, scanId);
	}
}
