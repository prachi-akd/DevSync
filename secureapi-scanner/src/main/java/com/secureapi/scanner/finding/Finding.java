package com.secureapi.scanner.finding;

import com.secureapi.scanner.engine.test.Confidence;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.spec.EndpointAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * A reported BOLA vulnerability. Evidence is stored only after redaction, so tokens and passwords
 * never reach the database or reports.
 */
@Entity
@Table(name = "findings", indexes = { @Index(name = "idx_findings_scan", columnList = "scan_id"),
		@Index(name = "idx_findings_run", columnList = "run_id"),
		@Index(name = "idx_findings_target", columnList = "target_id") })
public class Finding {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "scan_id", nullable = false)
	private Long scanId;

	@Column(name = "run_id", nullable = false)
	private Long runId;

	@Column(name = "target_id", nullable = false)
	private Long targetId;

	@Column(name = "test_case_id")
	private Long testCaseId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ScanApproach approach;

	@Column(name = "endpoint_id")
	private Long endpointId;

	@Column(nullable = false, length = 10)
	private String method;

	@Column(nullable = false, length = 500)
	private String path;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private EndpointAction action;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Severity severity;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Confidence confidence;

	@Column(nullable = false, length = 300)
	private String title;

	@Column(length = 1000)
	private String description;

	@Column(name = "resource_path", length = 500)
	private String resourcePath;

	@Column(name = "object_id", length = 200)
	private String objectId;

	@Column(name = "identifier", length = 200)
	private String identifier;

	@Column(name = "identifier_value", length = 200)
	private String identifierValue;

	@Column(name = "attacker_label", length = 80)
	private String attackerLabel;

	@Column(name = "attacker_username", length = 120)
	private String attackerUsername;

	@Column(name = "victim_label", length = 80)
	private String victimLabel;

	@Column(name = "exposed_object_ids", length = 2000)
	private String exposedObjectIds;

	@Lob
	@Column(name = "request_evidence")
	private String requestEvidence;

	@Lob
	@Column(name = "response_evidence")
	private String responseEvidence;

	@Column(name = "verification_method", length = 40)
	private String verificationMethod;

	@Lob
	@Column(name = "verification_evidence")
	private String verificationEvidence;

	@Enumerated(EnumType.STRING)
	@Column(name = "ground_truth", nullable = false, length = 20)
	private GroundTruthClassification groundTruth = GroundTruthClassification.NOT_AVAILABLE;

	@Enumerated(EnumType.STRING)
	@Column(name = "review_status", nullable = false, length = 20)
	private ReviewStatus reviewStatus = ReviewStatus.OPEN;

	@Column(name = "review_note", length = 1000)
	private String reviewNote;

	@Lob
	@Column(name = "remediation")
	private String remediation;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt = Instant.now();

	protected Finding() {
	}

	public Finding(Long scanId, Long runId, Long targetId, ScanApproach approach) {
		this.scanId = scanId;
		this.runId = runId;
		this.targetId = targetId;
		this.approach = approach;
	}

	private static String cut(String value, int max) {
		return value == null || value.length() <= max ? value : value.substring(0, max);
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

	public Long getTargetId() {
		return targetId;
	}

	public Long getTestCaseId() {
		return testCaseId;
	}

	public void setTestCaseId(Long testCaseId) {
		this.testCaseId = testCaseId;
	}

	public ScanApproach getApproach() {
		return approach;
	}

	public Long getEndpointId() {
		return endpointId;
	}

	public String getMethod() {
		return method;
	}

	public String getPath() {
		return path;
	}

	public void setEndpoint(Long endpointId, String method, String path, EndpointAction action) {
		this.endpointId = endpointId;
		this.method = method;
		this.path = cut(path, 500);
		this.action = action;
		this.severity = Severity.of(action);
		this.remediation = Remediation.forAction(action);
	}

	public EndpointAction getAction() {
		return action;
	}

	public Severity getSeverity() {
		return severity;
	}

	public Confidence getConfidence() {
		return confidence;
	}

	public void setConfidence(Confidence confidence) {
		this.confidence = confidence;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = cut(title, 300);
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = cut(description, 1000);
	}

	public String getResourcePath() {
		return resourcePath;
	}

	public String getObjectId() {
		return objectId;
	}

	public String getIdentifier() {
		return identifier;
	}

	public String getIdentifierValue() {
		return identifierValue;
	}

	public void setTarget(String resourcePath, String objectId, String identifier, String identifierValue) {
		this.resourcePath = cut(resourcePath, 500);
		this.objectId = cut(objectId, 200);
		this.identifier = cut(identifier, 200);
		this.identifierValue = cut(identifierValue, 200);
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

	public void setAccounts(String attackerLabel, String attackerUsername, String victimLabel) {
		this.attackerLabel = attackerLabel;
		this.attackerUsername = attackerUsername;
		this.victimLabel = victimLabel;
	}

	public String getExposedObjectIds() {
		return exposedObjectIds;
	}

	public void setExposedObjectIds(String exposedObjectIds) {
		this.exposedObjectIds = cut(exposedObjectIds, 2000);
	}

	public String getRequestEvidence() {
		return requestEvidence;
	}

	public String getResponseEvidence() {
		return responseEvidence;
	}

	public void setEvidence(String requestEvidence, String responseEvidence) {
		this.requestEvidence = requestEvidence;
		this.responseEvidence = responseEvidence;
	}

	public String getVerificationMethod() {
		return verificationMethod;
	}

	public String getVerificationEvidence() {
		return verificationEvidence;
	}

	public void setVerification(String method, String evidence) {
		this.verificationMethod = method;
		this.verificationEvidence = evidence;
	}

	public GroundTruthClassification getGroundTruth() {
		return groundTruth;
	}

	public void setGroundTruth(GroundTruthClassification groundTruth) {
		this.groundTruth = groundTruth;
	}

	public ReviewStatus getReviewStatus() {
		return reviewStatus;
	}

	public void setReviewStatus(ReviewStatus reviewStatus) {
		this.reviewStatus = reviewStatus;
	}

	public String getReviewNote() {
		return reviewNote;
	}

	public void setReviewNote(String reviewNote) {
		this.reviewNote = cut(reviewNote, 1000);
	}

	public String getRemediation() {
		return remediation;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
