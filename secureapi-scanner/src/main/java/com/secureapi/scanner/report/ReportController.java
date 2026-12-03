package com.secureapi.scanner.report;

import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.experiment.dto.ExperimentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Downloadable reports. HTML reports are served with a CSP that forbids scripts and remote content. */
@RestController
@RequestMapping("/api/reports")
@Tag(name = "Reports", description = "JSON, HTML and CSV exports")
public class ReportController {

	private static final String REPORT_CSP = "default-src 'none'; style-src 'unsafe-inline'; img-src data:";
	private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

	private final ReportService reports;

	public ReportController(ReportService reports) {
		this.reports = reports;
	}

	@GetMapping("/scans/{scanId}.json")
	@Operation(summary = "Full scan report (JSON)")
	public ResponseEntity<ScanReport> scanJson(CurrentUser user, @PathVariable Long scanId) {
		return download(reports.scanReport(user, scanId), MediaType.APPLICATION_JSON, "secureapi-scan-" + scanId + ".json");
	}

	@GetMapping("/scans/{scanId}.html")
	@Operation(summary = "Printable scan report (HTML)")
	public ResponseEntity<String> scanHtml(CurrentUser user, @PathVariable Long scanId) {
		return html(reports.scanHtml(user, scanId), "secureapi-scan-" + scanId + ".html");
	}

	@GetMapping("/scans/{scanId}/findings.csv")
	@Operation(summary = "Findings of a scan (CSV)")
	public ResponseEntity<String> scanCsv(CurrentUser user, @PathVariable Long scanId) {
		return download(reports.scanFindingsCsv(user, scanId), CSV, "secureapi-scan-" + scanId + "-findings.csv");
	}

	@GetMapping("/experiments/{experimentId}.json")
	@Operation(summary = "Experiment results (JSON)")
	public ResponseEntity<ExperimentResponse> experimentJson(CurrentUser user, @PathVariable Long experimentId) {
		return download(reports.experimentReport(user, experimentId), MediaType.APPLICATION_JSON,
				"secureapi-experiment-" + experimentId + ".json");
	}

	@GetMapping("/experiments/{experimentId}.csv")
	@Operation(summary = "Experiment results per scenario and approach (CSV)")
	public ResponseEntity<String> experimentCsv(CurrentUser user, @PathVariable Long experimentId) {
		return download(reports.experimentCsv(user, experimentId), CSV, "secureapi-experiment-" + experimentId + ".csv");
	}

	@GetMapping("/experiments/{experimentId}.html")
	@Operation(summary = "Printable experiment report (HTML)")
	public ResponseEntity<String> experimentHtml(CurrentUser user, @PathVariable Long experimentId) {
		return html(reports.experimentHtml(user, experimentId), "secureapi-experiment-" + experimentId + ".html");
	}

	private static ResponseEntity<String> html(String body, String filename) {
		return ResponseEntity.ok()
				.contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
				.header("Content-Security-Policy", REPORT_CSP)
				.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(filename).build().toString())
				.body(body);
	}

	private static <T> ResponseEntity<T> download(T body, MediaType type, String filename) {
		return ResponseEntity.ok()
				.contentType(type)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(filename).build().toString())
				.body(body);
	}
}
