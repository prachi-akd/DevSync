package com.secureapi.scanner.engine;

import com.secureapi.scanner.engine.test.TestCase;
import com.secureapi.scanner.engine.test.TestOutcome;
import com.secureapi.scanner.engine.test.TestRequestFactory;
import com.secureapi.scanner.engine.test.TestRequestFactory.PreparedRequest;
import com.secureapi.scanner.engine.test.Verdict;
import com.secureapi.scanner.engine.verification.StatusCodeJudge;
import com.secureapi.scanner.engine.verification.VulnerabilityVerifier;
import com.secureapi.scanner.finding.Finding;
import com.secureapi.scanner.finding.FindingRepository;
import com.secureapi.scanner.http.EvidenceRedactor;
import com.secureapi.scanner.http.HttpExchange;
import com.secureapi.scanner.ownership.OwnershipGraph;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.scan.ScanRun;
import com.secureapi.scanner.scan.TestCaseRecord;
import com.secureapi.scanner.scan.TestCaseRecordRepository;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Executes one test case, judges it with the approach's rule and persists the record and finding. */
@Component
public class TestExecutor {

	private final TestRequestFactory requests;
	private final StatusCodeJudge statusCodeJudge;
	private final VulnerabilityVerifier verifier;
	private final TestCaseRecordRepository records;
	private final FindingRepository findings;

	public TestExecutor(TestRequestFactory requests, StatusCodeJudge statusCodeJudge, VulnerabilityVerifier verifier,
			TestCaseRecordRepository records, FindingRepository findings) {
		this.requests = requests;
		this.statusCodeJudge = statusCodeJudge;
		this.verifier = verifier;
		this.records = records;
		this.findings = findings;
	}

	/** @param graph the ownership graph, or {@code null} for the baseline */
	public TestOutcome execute(ScanContext ctx, ScanRun run, TestCase tc, OwnershipGraph graph, int sequence) {
		PreparedRequest prepared = requests.build(ctx, tc, baseView(ctx, tc, graph));
		HttpExchange exchange = ctx.send(prepared.request(), RequestPurpose.TEST);
		TestOutcome outcome = tc.approach() == ScanApproach.BASELINE ? statusCodeJudge.judge(exchange)
				: verifier.verify(ctx, graph, tc, prepared, exchange);

		TestCaseRecord record = new TestCaseRecord(run.getScanId(), run.getId(), tc.approach(), sequence);
		record.describe(tc.endpoint().getId(), tc.endpoint().label(), tc.action(), tc.identifierLabel(), tc.value(),
				tc.canonicalObjectId(), tc.attacker().label(), tc.attacker().username(),
				tc.victim() == null ? null : tc.victim().label(), tc.expectation(), tc.rationale());
		record.result(exchange.status(), outcome.responseClass(), outcome.verdict(), outcome.confidence(),
				outcome.reason(), outcome.verificationMethod(), exchange.durationMs());
		record = records.save(record);

		if (outcome.verdict() == Verdict.VULNERABLE) {
			findings.save(finding(ctx, run, tc, outcome, prepared, exchange, record.getId()));
		}
		return outcome;
	}

	private static JsonNode baseView(ScanContext ctx, TestCase tc, OwnershipGraph graph) {
		if (tc.canonicalObjectId() == null) {
			return null;
		}
		if (graph != null) {
			return graph.find(tc.resourcePath(), tc.canonicalObjectId()).map(o -> o.ownerView()).orElse(null);
		}
		return ctx.observations().sample(tc.resourcePath(), tc.canonicalObjectId()).map(o -> o.body()).orElse(null);
	}

	private static Finding finding(ScanContext ctx, ScanRun run, TestCase tc, TestOutcome outcome,
			PreparedRequest prepared, HttpExchange exchange, Long testCaseId) {
		Finding f = new Finding(run.getScanId(), run.getId(), ctx.target().getId(), tc.approach());
		f.setTestCaseId(testCaseId);
		f.setEndpoint(tc.endpoint().getId(), tc.endpoint().getMethod(), tc.endpoint().getPath(), tc.action());
		f.setConfidence(outcome.confidence());
		f.setTitle(title(tc, outcome));
		f.setDescription(outcome.reason() + ". " + tc.rationale() + ".");
		f.setTarget(tc.resourcePath(), tc.canonicalObjectId(), tc.identifierLabel(), tc.value());
		f.setAccounts(tc.attacker().label(), tc.attacker().username(), tc.victim() == null ? null : tc.victim().label());
		if (!outcome.exposedObjectIds().isEmpty()) {
			f.setExposedObjectIds(String.join(",", outcome.exposedObjectIds()));
		}
		f.setEvidence(EvidenceRedactor.request(prepared.request()), EvidenceRedactor.response(exchange));
		f.setVerification(outcome.verificationMethod(),
				outcome.verificationEvidence() == null ? null : EvidenceRedactor.body(outcome.verificationEvidence()));
		return f;
	}

	private static String title(TestCase tc, TestOutcome outcome) {
		String endpoint = tc.endpoint().label();
		return switch (tc.action()) {
			case LIST -> endpoint + " exposes " + outcome.exposedObjectIds().size() + " object(s) of other users to "
					+ tc.attacker().label();
			case CREATE -> endpoint + " lets " + tc.attacker().label() + " create objects owned by another user";
			case READ -> "Unauthorized read of object " + tc.canonicalObjectId() + " via " + endpoint;
			case UPDATE, PATCH -> "Unauthorized modification of object " + tc.canonicalObjectId() + " via " + endpoint;
			case DELETE -> "Unauthorized deletion of object " + tc.canonicalObjectId() + " via " + endpoint;
			case OTHER -> "Broken object level authorization in " + endpoint;
		};
	}
}
