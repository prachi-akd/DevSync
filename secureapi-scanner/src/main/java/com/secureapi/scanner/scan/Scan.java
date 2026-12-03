package com.secureapi.scanner.scan;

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

@Entity
@Table(name = "scans", indexes = { @Index(name = "idx_scans_target", columnList = "target_id"),
		@Index(name = "idx_scans_owner", columnList = "owner_user_id"),
		@Index(name = "idx_scans_experiment", columnList = "experiment_id") })
public class Scan {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "owner_user_id", nullable = false)
	private Long ownerUserId;

	@Column(name = "target_id", nullable = false)
	private Long targetId;

	@Column(nullable = false, length = 120)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ScanMode mode;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ScanStatus status = ScanStatus.QUEUED;

	@Column(nullable = false)
	private int progress;

	@Column(length = 200)
	private String phase;

	@Lob
	@Column(name = "options_json")
	private String optionsJson;

	@Column(name = "scenario_label", length = 120)
	private String scenarioLabel;

	@Column(name = "experiment_id")
	private Long experimentId;

	@Column(name = "error_message", length = 1000)
	private String errorMessage;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt = Instant.now();

	@Column(name = "started_at")
	private Instant startedAt;

	@Column(name = "finished_at")
	private Instant finishedAt;

	protected Scan() {
	}

	public Scan(Long ownerUserId, Long targetId, String name, ScanMode mode, String optionsJson) {
		this.ownerUserId = ownerUserId;
		this.targetId = targetId;
		this.name = name;
		this.mode = mode;
		this.optionsJson = optionsJson;
	}

	public Long getId() {
		return id;
	}

	public Long getOwnerUserId() {
		return ownerUserId;
	}

	public Long getTargetId() {
		return targetId;
	}

	public String getName() {
		return name;
	}

	public ScanMode getMode() {
		return mode;
	}

	public ScanStatus getStatus() {
		return status;
	}

	public void setStatus(ScanStatus status) {
		this.status = status;
	}

	public int getProgress() {
		return progress;
	}

	public void setProgress(int progress) {
		this.progress = Math.max(0, Math.min(100, progress));
	}

	public String getPhase() {
		return phase;
	}

	public void setPhase(String phase) {
		this.phase = phase == null || phase.length() <= 200 ? phase : phase.substring(0, 200);
	}

	public String getOptionsJson() {
		return optionsJson;
	}

	public String getScenarioLabel() {
		return scenarioLabel;
	}

	public void setScenarioLabel(String scenarioLabel) {
		this.scenarioLabel = scenarioLabel;
	}

	public Long getExperimentId() {
		return experimentId;
	}

	public void setExperimentId(Long experimentId) {
		this.experimentId = experimentId;
	}

	public String getErrorMessage() {
		return errorMessage;
	}

	public void setErrorMessage(String errorMessage) {
		this.errorMessage = errorMessage == null || errorMessage.length() <= 1000 ? errorMessage
				: errorMessage.substring(0, 1000);
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getStartedAt() {
		return startedAt;
	}

	public void setStartedAt(Instant startedAt) {
		this.startedAt = startedAt;
	}

	public Instant getFinishedAt() {
		return finishedAt;
	}

	public void setFinishedAt(Instant finishedAt) {
		this.finishedAt = finishedAt;
	}
}
