package com.secureapi.scanner.dashboard;

import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.experiment.ExperimentService;
import com.secureapi.scanner.finding.FindingService;
import com.secureapi.scanner.finding.ReviewStatus;
import com.secureapi.scanner.finding.Severity;
import com.secureapi.scanner.finding.dto.FindingResponse;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.scan.ScanMode;
import com.secureapi.scanner.scan.ScanService;
import com.secureapi.scanner.scan.ScanStatus;
import com.secureapi.scanner.scan.dto.ComparisonResponse;
import com.secureapi.scanner.scan.dto.ScanResponse;
import com.secureapi.scanner.target.TargetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Dashboard")
public class DashboardController {

	private final TargetService targets;
	private final ScanService scans;
	private final FindingService findings;
	private final ExperimentService experiments;

	public DashboardController(TargetService targets, ScanService scans, FindingService findings,
			ExperimentService experiments) {
		this.targets = targets;
		this.scans = scans;
		this.findings = findings;
		this.experiments = experiments;
	}

	@GetMapping("/api/dashboard")
	@Operation(summary = "Overview of the caller's targets, scans and findings")
	public DashboardResponse dashboard(CurrentUser user) {
		List<ScanResponse> allScans = scans.list(user, null);
		List<FindingResponse> allFindings = findings.list(user, null, null, null, null);
		Map<String, Long> bySeverity = new LinkedHashMap<>();
		for (Severity s : Severity.values()) {
			bySeverity.put(s.name(), allFindings.stream().filter(f -> f.severity() == s).count());
		}
		Map<String, Long> byApproach = new LinkedHashMap<>();
		for (ScanApproach a : ScanApproach.values()) {
			byApproach.put(a.name(), allFindings.stream().filter(f -> f.approach() == a).count());
		}
		ComparisonResponse latest = allScans.stream()
				.filter(s -> s.mode() == ScanMode.COMPARATIVE && s.status() == ScanStatus.COMPLETED)
				.findFirst()
				.map(s -> scans.comparison(user, s.id()))
				.orElse(null);
		return new DashboardResponse(targets.list(user).size(), allScans.size(),
				(int) allScans.stream().filter(s -> !s.status().isTerminal()).count(), experiments.list(user).size(),
				allFindings.size(), (int) allFindings.stream().filter(f -> f.reviewStatus() == ReviewStatus.OPEN).count(),
				bySeverity, byApproach, allScans.stream().limit(8).toList(), latest);
	}

	@GetMapping("/api/health")
	@Operation(summary = "Liveness check (no authentication)")
	public Map<String, Object> health() {
		return Map.of("status", "UP", "time", Instant.now().toString());
	}
}
