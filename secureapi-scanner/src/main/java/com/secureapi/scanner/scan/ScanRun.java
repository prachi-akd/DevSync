package com.secureapi.scanner.scan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;

/** One approach's execution within a scan (a comparative scan has two). */
@Entity
@Table(name = "scan_runs")
public class ScanRun {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "scan_id", nullable = false)
	private Long scanId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ScanApproach approach;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ScanStatus status = ScanStatus.RUNNING;

	@Column(name = "candidate_tests", nullable = false)
	private int candidateTests;

	@Column(name = "pruned_tests", nullable = false)
	private int prunedTests;

	@Column(name = "generated_tests", nullable = false)
	private int generatedTests;

	@Column(name = "executed_tests", nullable = false)
	private int executedTests;

	@Column(name = "vulnerable_tests", nullable = false)
	private int vulnerableTests;

	@Column(name = "inconclusive_tests", nullable = false)
	private int inconclusiveTests;

	@Column(name = "error_tests", nullable = false)
	private int errorTests;

	@Column(name = "discovery_requests", nullable = false)
	private int discoveryRequests;

	@Column(name = "test_requests", nullable = false)
	private int testRequests;

	@Column(name = "verification_requests", nullable = false)
	private int verificationRequests;

	@Column(name = "control_requests", nullable = false)
	private int controlRequests;

	@Column(name = "duration_ms", nullable = false)
	private long durationMs;

	@Lob
	@Column(name = "ground_truth_json")
	private String groundTruthJson;

	@Lob
	@Column(name = "metrics_json")
	private String metricsJson;

	@Lob
	@Column(name = "ownership_summary_json")
	private String ownershipSummaryJson;

	@Lob
	@Column(name = "notes")
	private String notes;

	@Column(name = "started_at", nullable = false)
	private Instant startedAt = Instant.now();

	@Column(name = "finished_at")
	private Instant finishedAt;

	protected ScanRun() {
	}

	public ScanRun(Long scanId, ScanApproach approach) {
		this.scanId = scanId;
		this.approach = approach;
	}

	public Long getId() {
		return id;
	}

	public Long getScanId() {
		return scanId;
	}

	public ScanApproach getApproach() {
		return approach;
	}

	public ScanStatus getStatus() {
		return status;
	}

	public void setStatus(ScanStatus status) {
		this.status = status;
	}

	public int getCandidateTests() {
		return candidateTests;
	}

	public int getPrunedTests() {
		return prunedTests;
	}

	public int getGeneratedTests() {
		return generatedTests;
	}

	public void setGeneration(int candidates, int pruned, int generated) {
		this.candidateTests = candidates;
		this.prunedTests = pruned;
		this.generatedTests = generated;
	}

	public int getExecutedTests() {
		return executedTests;
	}

	public int getVulnerableTests() {
		return vulnerableTests;
	}

	public int getInconclusiveTests() {
		return inconclusiveTests;
	}

	public int getErrorTests() {
		return errorTests;
	}

	public void setResults(int executed, int vulnerable, int inconclusive, int errors) {
		this.executedTests = executed;
		this.vulnerableTests = vulnerable;
		this.inconclusiveTests = inconclusive;
		this.errorTests = errors;
	}

	public int getDiscoveryRequests() {
		return discoveryRequests;
	}

	public int getTestRequests() {
		return testRequests;
	}

	public int getVerificationRequests() {
		return verificationRequests;
	}

	public int getControlRequests() {
		return controlRequests;
	}

	public void setRequests(int discovery, int test, int verification, int control) {
		this.discoveryRequests = discovery;
		this.testRequests = test;
		this.verificationRequests = verification;
		this.controlRequests = control;
	}

	public int getScannerRequests() {
		return discoveryRequests + testRequests + verificationRequests;
	}

	public long getDurationMs() {
		return durationMs;
	}

	public void setDurationMs(long durationMs) {
		this.durationMs = durationMs;
	}

	public String getGroundTruthJson() {
		return groundTruthJson;
	}

	public void setGroundTruthJson(String groundTruthJson) {
		this.groundTruthJson = groundTruthJson;
	}

	public String getMetricsJson() {
		return metricsJson;
	}

	public void setMetricsJson(String metricsJson) {
		this.metricsJson = metricsJson;
	}

	public String getOwnershipSummaryJson() {
		return ownershipSummaryJson;
	}

	public void setOwnershipSummaryJson(String ownershipSummaryJson) {
		this.ownershipSummaryJson = ownershipSummaryJson;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public Instant getStartedAt() {
		return startedAt;
	}

	public Instant getFinishedAt() {
		return finishedAt;
	}

	public void setFinishedAt(Instant finishedAt) {
		this.finishedAt = finishedAt;
	}
}
