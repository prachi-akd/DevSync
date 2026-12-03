package com.secureapi.scanner.scan;

import com.secureapi.scanner.account.AccountRole;
import com.secureapi.scanner.account.TargetAccountRepository;
import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.engine.ScanCancellation;
import com.secureapi.scanner.experiment.ExperimentRepository;
import com.secureapi.scanner.finding.FindingRepository;
import com.secureapi.scanner.scan.dto.ComparisonResponse;
import com.secureapi.scanner.scan.dto.RunSummary;
import com.secureapi.scanner.scan.dto.ScanRequest;
import com.secureapi.scanner.scan.dto.ScanResponse;
import com.secureapi.scanner.scan.dto.TestCaseResponse;
import com.secureapi.scanner.spec.ApiEndpoint;
import com.secureapi.scanner.spec.ApiEndpointRepository;
import com.secureapi.scanner.target.Target;
import com.secureapi.scanner.target.TargetDeletedEvent;
import com.secureapi.scanner.target.TargetRepository;
import com.secureapi.scanner.target.TargetService;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ScanService {

	static final List<ScanStatus> ACTIVE = List.of(ScanStatus.QUEUED, ScanStatus.RUNNING);

	private final ScanRepository scans;
	private final ScanRunRepository runs;
	private final TestCaseRecordRepository testCases;
	private final FindingRepository findings;
	private final TargetService targetService;
	private final TargetRepository targets;
	private final ApiEndpointRepository endpoints;
	private final TargetAccountRepository accounts;
	private final ScanLauncher launcher;
	private final ScanCancellation cancellation;
	private final ExperimentRepository experiments;

	public ScanService(ScanRepository scans, ScanRunRepository runs, TestCaseRecordRepository testCases,
			FindingRepository findings, TargetService targetService, TargetRepository targets,
			ApiEndpointRepository endpoints, TargetAccountRepository accounts, ScanLauncher launcher,
			ScanCancellation cancellation, ExperimentRepository experiments) {
		this.experiments = experiments;
		this.scans = scans;
		this.runs = runs;
		this.testCases = testCases;
		this.findings = findings;
		this.targetService = targetService;
		this.targets = targets;
		this.endpoints = endpoints;
		this.accounts = accounts;
		this.launcher = launcher;
		this.cancellation = cancellation;
	}

	public ScanResponse create(CurrentUser user, ScanRequest request) {
		Scan scan = queue(user, request.targetId(), request.name(), request.mode(), options(request.options()));
		launcher.submitAfterCommit(scan.getId());
		return toResponse(scan);
	}

	/** Validates and stores a queued scan without launching it (experiments run their scans themselves). */
	public Scan queue(CurrentUser user, Long targetId, String name, ScanMode mode, ScanOptions options) {
		Target target = targetService.requireAccessible(user, targetId);
		requireReady(target);
		String scanName = name == null || name.isBlank()
				? mode + " scan " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
				: name.strip();
		return scans.save(new Scan(user.id(), target.getId(), scanName, mode, Json.write(options)));
	}

	public void requireReady(Target target) {
		if (!target.isAuthorizationConfirmed()) {
			throw ApiException.unprocessable("Confirm that you are authorized to test this target first");
		}
		List<ApiEndpoint> all = endpoints.findAllByTargetIdOrderByPathAscMethodAsc(target.getId());
		if (all.stream().noneMatch(ApiEndpoint::isScannable)) {
			throw ApiException.unprocessable("Import an API specification with at least one testable endpoint first");
		}
		if (accounts.findAllByTargetIdAndRoleOrderByIdAsc(target.getId(), AccountRole.TEST_USER).size() < 2) {
			throw ApiException.unprocessable("At least two test accounts are required");
		}
		if (scans.existsByTargetIdAndStatusIn(target.getId(), ACTIVE)
				|| experiments.existsByTargetIdAndStatusIn(target.getId(), ACTIVE)) {
			throw ApiException.conflict("A scan or experiment on this target is already queued or running");
		}
	}

	static ScanOptions options(ScanOptions requested) {
		return requested == null ? ScanOptions.defaults() : requested.normalized();
	}

	@Transactional(readOnly = true)
	public List<ScanResponse> list(CurrentUser user, Long targetId) {
		List<Scan> result;
		if (targetId != null) {
			targetService.requireAccessible(user, targetId);
			result = scans.findAllByTargetIdOrderByCreatedAtDesc(targetId);
		}
		else {
			result = user.isAdmin() ? scans.findAllByOrderByCreatedAtDesc()
					: scans.findAllByOwnerUserIdOrderByCreatedAtDesc(user.id());
		}
		Map<Long, String> names = targetNames(result);
		return result.stream().map(s -> ScanResponse.from(s, names.get(s.getTargetId()), List.of())).toList();
	}

	@Transactional(readOnly = true)
	public ScanResponse get(CurrentUser user, Long scanId) {
		return toResponse(requireAccessible(user, scanId));
	}

	public ScanResponse cancel(CurrentUser user, Long scanId) {
		Scan scan = requireAccessible(user, scanId);
		if (scan.getStatus().isTerminal()) {
			throw ApiException.conflict("Scan has already finished");
		}
		cancellation.request(scanId);
		if (scan.getStatus() == ScanStatus.QUEUED) {
			scan.setStatus(ScanStatus.CANCELLED);
			scan.setPhase("Cancelled");
		}
		return toResponse(scan);
	}

	public void delete(CurrentUser user, Long scanId) {
		Scan scan = requireAccessible(user, scanId);
		if (!scan.getStatus().isTerminal()) {
			throw ApiException.conflict("Cancel the scan before deleting it");
		}
		if (scan.getExperimentId() != null && experiments.existsById(scan.getExperimentId())) {
			throw ApiException.conflict("This scan belongs to an experiment; delete the experiment instead");
		}
		deleteWithData(scan);
	}

	/** Removes a finished scan with its runs, test cases and findings (no access check). */
	public void deleteWithData(Scan scan) {
		deleteData(scan.getId());
		scans.delete(scan);
	}

	@Transactional(readOnly = true)
	public Page<TestCaseResponse> testCases(CurrentUser user, Long scanId, Long runId, int page, int size) {
		requireAccessible(user, scanId);
		ScanRun run = runs.findById(runId).filter(r -> r.getScanId().equals(scanId))
				.orElseThrow(() -> ApiException.notFound("Run not found"));
		return testCases.findAllByRunIdOrderBySequenceAsc(run.getId(), PageRequest.of(page, Math.min(size, 500)))
				.map(TestCaseResponse::from);
	}

	@Transactional(readOnly = true)
	public ComparisonResponse comparison(CurrentUser user, Long scanId) {
		ScanResponse scan = toResponse(requireAccessible(user, scanId));
		RunSummary baseline = scan.runs().stream().filter(r -> r.approach() == ScanApproach.BASELINE).findFirst()
				.orElse(null);
		RunSummary aware = scan.runs().stream().filter(r -> r.approach() == ScanApproach.OWNERSHIP_AWARE).findFirst()
				.orElse(null);
		return ComparisonResponse.of(scanId, baseline, aware);
	}

	/** Loads a scan the caller may see; others' scans are reported as not found. */
	@Transactional(readOnly = true)
	public Scan requireAccessible(CurrentUser user, Long scanId) {
		return scans.findById(scanId).filter(s -> user.isAdmin() || s.getOwnerUserId().equals(user.id()))
				.orElseThrow(() -> ApiException.notFound("Scan not found"));
	}

	@Transactional(readOnly = true)
	public ScanResponse toResponse(Scan scan) {
		Map<Long, Long> findingCounts = findings.findAllByScanIdOrderByIdAsc(scan.getId()).stream()
				.collect(Collectors.groupingBy(f -> f.getRunId(), Collectors.counting()));
		List<RunSummary> summaries = runs.findAllByScanIdOrderByIdAsc(scan.getId()).stream()
				.map(r -> RunSummary.from(r, findingCounts.getOrDefault(r.getId(), 0L)))
				.toList();
		String targetName = targets.findById(scan.getTargetId()).map(Target::getName).orElse(null);
		return ScanResponse.from(scan, targetName, summaries);
	}

	private Map<Long, String> targetNames(List<Scan> list) {
		List<Long> ids = list.stream().map(Scan::getTargetId).filter(Objects::nonNull).distinct().toList();
		Map<Long, String> names = new HashMap<>();
		targets.findAllById(ids).forEach(t -> names.put(t.getId(), t.getName()));
		return names;
	}

	void deleteData(Long scanId) {
		findings.deleteAllByScanId(scanId);
		testCases.deleteAllByScanId(scanId);
		runs.deleteAllByScanId(scanId);
	}

	@EventListener
	void onTargetDeleted(TargetDeletedEvent event) {
		List<Scan> targetScans = scans.findAllByTargetIdOrderByCreatedAtDesc(event.targetId());
		if (targetScans.stream().anyMatch(s -> !s.getStatus().isTerminal())) {
			throw ApiException.conflict("Cancel running scans of this target before deleting it");
		}
		targetScans.forEach(s -> deleteData(s.getId()));
		scans.deleteAll(targetScans);
	}
}
