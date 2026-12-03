package com.secureapi.scanner.report;

import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.evaluation.ConfusionMatrix;
import com.secureapi.scanner.evaluation.EvaluationResult;
import com.secureapi.scanner.experiment.ExperimentService;
import com.secureapi.scanner.experiment.dto.ExperimentAggregate;
import com.secureapi.scanner.experiment.dto.ExperimentAggregate.ApproachTotals;
import com.secureapi.scanner.experiment.dto.ExperimentAggregate.RunMetrics;
import com.secureapi.scanner.experiment.dto.ExperimentAggregate.ScenarioResult;
import com.secureapi.scanner.experiment.dto.ExperimentResponse;
import com.secureapi.scanner.finding.FindingRepository;
import com.secureapi.scanner.finding.dto.FindingDetailResponse;
import com.secureapi.scanner.scan.ScanMode;
import com.secureapi.scanner.scan.ScanService;
import com.secureapi.scanner.scan.dto.ComparisonResponse;
import com.secureapi.scanner.scan.dto.RunSummary;
import com.secureapi.scanner.scan.dto.ScanResponse;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReportService {

	static final String VERSION = "1.0";

	private final ScanService scans;
	private final FindingRepository findings;
	private final ExperimentService experiments;

	public ReportService(ScanService scans, FindingRepository findings, ExperimentService experiments) {
		this.scans = scans;
		this.findings = findings;
		this.experiments = experiments;
	}

	public ScanReport scanReport(CurrentUser user, Long scanId) {
		ScanResponse scan = scans.get(user, scanId);
		ComparisonResponse comparison = scan.mode() == ScanMode.COMPARATIVE ? scans.comparison(user, scanId) : null;
		List<FindingDetailResponse> details = findings.findAllByScanIdOrderByIdAsc(scanId).stream()
				.map(FindingDetailResponse::from).toList();
		return new ScanReport(VERSION, Instant.now(), scan, comparison, details);
	}

	public String scanHtml(CurrentUser user, Long scanId) {
		ScanReport report = scanReport(user, scanId);
		ScanResponse scan = report.scan();
		Html html = Html.document("SecureAPI scan report – " + scan.name());
		html.element("h1", "BOLA scan report: " + scan.name());
		html.raw("<table>")
				.row("Target", scan.targetName())
				.row("Mode", scan.mode())
				.row("Status", scan.status())
				.row("Scenario", scan.scenarioLabel() != null ? scan.scenarioLabel() : targetScenario(scan))
				.row("Started", scan.startedAt())
				.row("Finished", scan.finishedAt())
				.row("Generated", report.generatedAt())
				.raw("</table>");

		html.element("h2", "Results by approach");
		html.raw("<table>").headerRow("Approach", "Status", "Tests", "Pruned", "Findings", "TP", "FP", "FN", "TN",
				"Precision", "Recall", "F1", "FPR", "Scanner requests", "Duration (ms)");
		for (RunSummary run : scan.runs()) {
			ConfusionMatrix m = run.metrics() == null ? null : run.metrics().overall();
			html.row(run.approach(), run.status(), run.executedTests(), run.prunedTests(), run.findingCount(),
					m == null ? "–" : m.truePositives(), m == null ? "–" : m.falsePositives(),
					m == null ? "–" : m.falseNegatives(), m == null ? "–" : m.trueNegatives(),
					Html.percent(m == null ? null : m.precision()), Html.percent(m == null ? null : m.recall()),
					Html.percent(m == null ? null : m.f1()), Html.percent(m == null ? null : m.falsePositiveRate()),
					run.scannerRequests(), run.durationMs());
		}
		html.raw("</table>");

		for (RunSummary run : scan.runs()) {
			EvaluationResult metrics = run.metrics();
			if (metrics == null || metrics.perAction().isEmpty()) {
				continue;
			}
			html.element("h2", run.approach() + ": per operation");
			html.raw("<table>").headerRow("Operation", "TP", "FP", "FN", "TN", "Precision", "Recall", "F1");
			for (Map.Entry<String, ConfusionMatrix> e : metrics.perAction().entrySet()) {
				ConfusionMatrix m = e.getValue();
				html.row(e.getKey(), m.truePositives(), m.falsePositives(), m.falseNegatives(), m.trueNegatives(),
						Html.percent(m.precision()), Html.percent(m.recall()), Html.percent(m.f1()));
			}
			html.raw("</table>");
			if (!run.notes().isEmpty()) {
				html.raw("<ul>");
				run.notes().forEach(n -> html.element("li", n));
				html.raw("</ul>");
			}
		}

		html.element("h2", "Findings (" + report.findings().size() + ")");
		for (FindingDetailResponse f : report.findings()) {
			html.raw("<div class=\"finding\"><h3><span class=\"").text(f.summary().severity()).raw("\">")
					.text(f.summary().severity()).raw("</span> ").text(f.summary().title()).raw("</h3>");
			html.raw("<table>")
					.row("Approach", f.summary().approach())
					.row("Endpoint", f.summary().method() + " " + f.summary().path())
					.row("Attacker / owner", f.summary().attacker() + " / " + (f.summary().victim() == null ? "–"
							: f.summary().victim()))
					.row("Confidence", f.summary().confidence())
					.row("Ground truth", f.summary().groundTruth())
					.row("Review", f.summary().reviewStatus())
					.row("Verification", f.verificationMethod())
					.raw("</table>");
			html.element("p", f.description());
			html.raw("<strong>Request</strong>").element("pre", f.requestEvidence());
			html.raw("<strong>Response</strong>").element("pre", f.responseEvidence());
			if (f.verificationEvidence() != null) {
				html.raw("<strong>Verification evidence</strong>").element("pre", f.verificationEvidence());
			}
			html.raw("<strong>Remediation</strong>").element("p", f.remediation());
			html.raw("</div>");
		}
		return html.end();
	}

	public String scanFindingsCsv(CurrentUser user, Long scanId) {
		ScanReport report = scanReport(user, scanId);
		Csv csv = new Csv().row("id", "approach", "severity", "confidence", "action", "method", "path", "objectId",
				"attacker", "victim", "groundTruth", "reviewStatus", "verification", "title");
		for (FindingDetailResponse f : report.findings()) {
			var s = f.summary();
			csv.row(s.id(), s.approach(), s.severity(), s.confidence(), s.action(), s.method(), s.path(), s.objectId(),
					s.attacker(), s.victim(), s.groundTruth(), s.reviewStatus(), f.verificationMethod(), s.title());
		}
		return csv.toString();
	}

	public ExperimentResponse experimentReport(CurrentUser user, Long experimentId) {
		return experiments.get(user, experimentId);
	}

	public String experimentCsv(CurrentUser user, Long experimentId) {
		ExperimentAggregate results = experimentReport(user, experimentId).results();
		Csv csv = new Csv().row("scenario", "targetScenario", "scanId", "approach", "status", "tp", "fp", "fn", "tn",
				"precision", "recall", "f1", "accuracy", "falsePositiveRate", "candidateTests", "prunedTests",
				"executedTests", "testRequests", "scannerRequests", "durationMs");
		if (results == null) {
			return csv.toString();
		}
		for (ScenarioResult row : results.scenarios()) {
			metricsRow(csv, row, "BASELINE", row.baseline());
			metricsRow(csv, row, "OWNERSHIP_AWARE", row.ownershipAware());
		}
		return csv.toString();
	}

	private static void metricsRow(Csv csv, ScenarioResult row, String approach, RunMetrics m) {
		if (m == null) {
			return;
		}
		ConfusionMatrix c = m.metrics();
		csv.row(row.label(), row.scenario(), row.scanId(), approach, m.status(), c == null ? null : c.truePositives(),
				c == null ? null : c.falsePositives(), c == null ? null : c.falseNegatives(),
				c == null ? null : c.trueNegatives(), c == null ? null : c.precision(), c == null ? null : c.recall(),
				c == null ? null : c.f1(), c == null ? null : c.accuracy(), c == null ? null : c.falsePositiveRate(),
				m.candidateTests(), m.prunedTests(), m.executedTests(), m.testRequests(), m.scannerRequests(),
				m.durationMs());
	}

	public String experimentHtml(CurrentUser user, Long experimentId) {
		ExperimentResponse e = experimentReport(user, experimentId);
		Html html = Html.document("SecureAPI experiment – " + e.name());
		html.element("h1", "Experiment: " + e.name());
		html.raw("<table>").row("Target", e.targetName()).row("Status", e.status())
				.row("Scenarios", e.scenarios().size()).row("Started", e.startedAt()).row("Finished", e.finishedAt())
				.raw("</table>");
		ExperimentAggregate results = e.results();
		if (results != null) {
			html.element("h2", "Totals (micro-averaged over scenarios)");
			html.raw("<table>").headerRow("Approach", "Scenarios", "TP", "FP", "FN", "TN", "Precision", "Recall", "F1",
					"FPR", "Macro F1", "Pruned tests", "Test requests", "Scanner requests", "Duration (ms)");
			for (Map.Entry<String, ApproachTotals> t : results.totals().entrySet()) {
				ApproachTotals a = t.getValue();
				ConfusionMatrix m = a.micro();
				html.row(t.getKey(), a.scenarios(), m.truePositives(), m.falsePositives(), m.falseNegatives(),
						m.trueNegatives(), Html.percent(m.precision()), Html.percent(m.recall()), Html.percent(m.f1()),
						Html.percent(m.falsePositiveRate()), Html.percent(a.macroF1()), a.prunedTests(), a.testRequests(),
						a.scannerRequests(), a.durationMs());
			}
			html.raw("</table>");
			html.element("h2", "Per scenario");
			html.raw("<table>").headerRow("Scenario", "Status", "Baseline TP/FP/FN", "Baseline P / R / F1",
					"Ownership-aware TP/FP/FN", "Ownership-aware P / R / F1", "Baseline req.", "Ownership-aware req.");
			for (ScenarioResult row : results.scenarios()) {
				html.row(row.label(), row.status(), counts(row.baseline()), ratios(row.baseline()),
						counts(row.ownershipAware()), ratios(row.ownershipAware()),
						row.baseline() == null ? "–" : row.baseline().scannerRequests(),
						row.ownershipAware() == null ? "–" : row.ownershipAware().scannerRequests());
			}
			html.raw("</table>");
		}
		return html.end();
	}

	private static String targetScenario(ScanResponse scan) {
		return scan.runs().stream().map(RunSummary::metrics).filter(m -> m != null && m.scenario() != null)
				.map(EvaluationResult::scenario).findFirst().orElse(null);
	}

	private static String counts(RunMetrics m) {
		if (m == null || m.metrics() == null) {
			return "–";
		}
		return m.metrics().truePositives() + " / " + m.metrics().falsePositives() + " / " + m.metrics().falseNegatives();
	}

	private static String ratios(RunMetrics m) {
		if (m == null || m.metrics() == null) {
			return "–";
		}
		return Html.percent(m.metrics().precision()) + " / " + Html.percent(m.metrics().recall()) + " / "
				+ Html.percent(m.metrics().f1());
	}
}
