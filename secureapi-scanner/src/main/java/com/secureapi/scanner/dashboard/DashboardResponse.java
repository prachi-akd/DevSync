package com.secureapi.scanner.dashboard;

import com.secureapi.scanner.scan.dto.ComparisonResponse;
import com.secureapi.scanner.scan.dto.ScanResponse;
import java.util.List;
import java.util.Map;

/**
 * @param latestComparison the most recent completed comparative scan, or {@code null}
 */
public record DashboardResponse(int targets, int scans, int activeScans, int experiments, int findings,
		int openFindings, Map<String, Long> findingsBySeverity, Map<String, Long> findingsByApproach,
		List<ScanResponse> recentScans, ComparisonResponse latestComparison) {
}
