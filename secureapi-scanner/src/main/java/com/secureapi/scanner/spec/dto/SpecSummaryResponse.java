package com.secureapi.scanner.spec.dto;

import com.secureapi.scanner.spec.ApiSpecDocument;
import com.secureapi.scanner.spec.SpecFormat;
import java.time.Instant;
import java.util.List;

public record SpecSummaryResponse(Long id, SpecFormat format, String title, String version, String serverUrl,
		String sourceName, int endpointCount, long testableCount, List<String> warnings, Instant importedAt) {

	public static SpecSummaryResponse from(ApiSpecDocument d, long testableCount) {
		List<String> warnings = d.getWarnings() == null || d.getWarnings().isBlank() ? List.of()
				: List.of(d.getWarnings().split("\n"));
		return new SpecSummaryResponse(d.getId(), d.getFormat(), d.getTitle(), d.getSpecVersion(), d.getServerUrl(),
				d.getSourceName(), d.getEndpointCount(), testableCount, warnings, d.getImportedAt());
	}
}
