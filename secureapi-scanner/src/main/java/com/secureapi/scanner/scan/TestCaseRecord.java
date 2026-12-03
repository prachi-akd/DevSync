package com.secureapi.scanner.scan;

import com.secureapi.scanner.engine.analysis.ResponseClass;
import com.secureapi.scanner.engine.test.Confidence;
import com.secureapi.scanner.engine.test.Expectation;
import com.secureapi.scanner.engine.test.Verdict;
import com.secureapi.scanner.spec.EndpointAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** An executed test case and its outcome, kept for auditability of every verdict. */
@Entity
@Table(name = "test_cases", indexes = @Index(name = "idx_test_cases_run", columnList = "run_id"))
public class TestCaseRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "scan_id", nullable = false)
	private Long scanId;

	@Column(name = "run_id", nullable = false)
	private Long runId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ScanApproach approach;

	@Column(nullable = false)
	private int sequence;

	@Column(name = "endpoint_id")
	private Long endpointId;

	@Column(name = "endpoint_label", nullable = false, length = 520)
	private String endpointLabel;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private EndpointAction action;

	@Column(length = 200)
	private String identifier;

	@Column(name = "identifier_value", length = 200)
	private String value;

	@Column(name = "object_id", length = 200)
	private String objectId;

	@Column(name = "attacker_label", length = 80)
	private String attackerLabel;

	@Column(name = "attacker_username", length = 120)
	private String attackerUsername;

	@Column(name = "victim_label", length = 80)
	private String victimLabel;

	@Enumerated(EnumType.STRING)
	@Column(length = 10)
	private Expectation expectation;

	@Column(length = 500)
	private String rationale;

	@Column(name = "status_code", nullable = false)
	private int statusCode;

	@Enumerated(EnumType.STRING)
	@Column(name = "response_class", length = 20)
	private ResponseClass responseClass;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Verdict verdict;

	@Enumerated(EnumType.STRING)
	@Column(length = 10)
	private Confidence confidence;

	@Column(length = 500)
	private String reason;

	@Column(name = "verification_method", length = 40)
	private String verificationMethod;

	@Column(name = "duration_ms", nullable = false)
	private long durationMs;

	protected TestCaseRecord() {
	}

	public TestCaseRecord(Long scanId, Long runId, ScanApproach approach, int sequence) {
		this.scanId = scanId;
		this.runId = runId;
		this.approach = approach;
		this.sequence = sequence;
	}

	private static String cut(String value, int max) {
		return value == null || value.length() <= max ? value : value.substring(0, max);
	}

	public void describe(Long endpointId, String endpointLabel, EndpointAction action, String identifier, String value,
			String objectId, String attackerLabel, String attackerUsername, String victimLabel, Expectation expectation,
			String rationale) {
		this.endpointId = endpointId;
		this.endpointLabel = cut(endpointLabel, 520);
		this.action = action;
		this.identifier = cut(identifier, 200);
		this.value = cut(value, 200);
		this.objectId = cut(objectId, 200);
		this.attackerLabel = attackerLabel;
		this.attackerUsername = attackerUsername;
		this.victimLabel = victimLabel;
		this.expectation = expectation;
		this.rationale = cut(rationale, 500);
	}

	public void result(int statusCode, ResponseClass responseClass, Verdict verdict, Confidence confidence, String reason,
			String verificationMethod, long durationMs) {
		this.statusCode = statusCode;
		this.responseClass = responseClass;
		this.verdict = verdict;
		this.confidence = confidence;
		this.reason = cut(reason, 500);
		this.verificationMethod = verificationMethod;
		this.durationMs = durationMs;
	}

	public Long getId() {
		return id;
	}

	public Long getScanId() {
		return scanId;
	}

	public Long getRunId() {
		return runId;
	}

	public ScanApproach getApproach() {
		return approach;
	}

	public int getSequence() {
		return sequence;
	}

	public Long getEndpointId() {
		return endpointId;
	}

	public String getEndpointLabel() {
		return endpointLabel;
	}

	public EndpointAction getAction() {
		return action;
	}

	public String getIdentifier() {
		return identifier;
	}

	public String getValue() {
		return value;
	}

	public String getObjectId() {
		return objectId;
	}

	public String getAttackerLabel() {
		return attackerLabel;
	}

	public String getAttackerUsername() {
		return attackerUsername;
	}

	public String getVictimLabel() {
		return victimLabel;
	}

	public Expectation getExpectation() {
		return expectation;
	}

	public String getRationale() {
		return rationale;
	}

	public int getStatusCode() {
		return statusCode;
	}

	public ResponseClass getResponseClass() {
		return responseClass;
	}

	public Verdict getVerdict() {
		return verdict;
	}

	public Confidence getConfidence() {
		return confidence;
	}

	public String getReason() {
		return reason;
	}

	public String getVerificationMethod() {
		return verificationMethod;
	}

	public long getDurationMs() {
		return durationMs;
	}
}
