package com.secureapi.scanner.report;

import com.secureapi.scanner.finding.dto.FindingDetailResponse;
import com.secureapi.scanner.scan.dto.ComparisonResponse;
import com.secureapi.scanner.scan.dto.ScanResponse;
import java.time.Instant;
import java.util.List;

/** Complete, self-contained record of one scan (all evidence already redacted). */
public record ScanReport(String reportVersion, Instant generatedAt, ScanResponse scan, ComparisonResponse comparison,
		List<FindingDetailResponse> findings) {
}
