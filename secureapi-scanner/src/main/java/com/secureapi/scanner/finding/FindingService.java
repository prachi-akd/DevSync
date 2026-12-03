package com.secureapi.scanner.finding;

import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.finding.dto.FindingDetailResponse;
import com.secureapi.scanner.finding.dto.FindingResponse;
import com.secureapi.scanner.finding.dto.FindingReviewRequest;
import com.secureapi.scanner.scan.Scan;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.scan.ScanRepository;
import com.secureapi.scanner.scan.ScanService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FindingService {

	private final FindingRepository findings;
	private final ScanRepository scans;
	private final ScanService scanService;

	public FindingService(FindingRepository findings, ScanRepository scans, ScanService scanService) {
		this.findings = findings;
		this.scans = scans;
		this.scanService = scanService;
	}

	@Transactional(readOnly = true)
	public List<FindingResponse> list(CurrentUser user, Long scanId, ScanApproach approach, Severity severity,
			ReviewStatus reviewStatus) {
		List<Finding> result;
		if (scanId != null) {
			scanService.requireAccessible(user, scanId);
			result = findings.findAllByScanIdOrderByIdAsc(scanId);
		}
		else {
			List<Long> scanIds = (user.isAdmin() ? scans.findAllByOrderByCreatedAtDesc()
					: scans.findAllByOwnerUserIdOrderByCreatedAtDesc(user.id())).stream().map(Scan::getId).toList();
			result = scanIds.isEmpty() ? List.of() : findings.findAllByScanIdInOrderByIdAsc(scanIds);
		}
		return result.stream()
				.filter(f -> approach == null || f.getApproach() == approach)
				.filter(f -> severity == null || f.getSeverity() == severity)
				.filter(f -> reviewStatus == null || f.getReviewStatus() == reviewStatus)
				.map(FindingResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public FindingDetailResponse get(CurrentUser user, Long findingId) {
		return FindingDetailResponse.from(requireAccessible(user, findingId));
	}

	public FindingDetailResponse review(CurrentUser user, Long findingId, FindingReviewRequest request) {
		Finding finding = requireAccessible(user, findingId);
		finding.setReviewStatus(request.reviewStatus());
		finding.setReviewNote(request.note() == null || request.note().isBlank() ? null : request.note().strip());
		return FindingDetailResponse.from(finding);
	}

	private Finding requireAccessible(CurrentUser user, Long findingId) {
		Finding finding = findings.findById(findingId).orElseThrow(() -> ApiException.notFound("Finding not found"));
		try {
			scanService.requireAccessible(user, finding.getScanId());
		}
		catch (ApiException ex) {
			throw ApiException.notFound("Finding not found");
		}
		return finding;
	}
}
