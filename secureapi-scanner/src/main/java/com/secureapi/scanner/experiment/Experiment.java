package com.secureapi.scanner.experiment;

import com.secureapi.scanner.scan.ScanStatus;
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

/** A research experiment: one comparative scan per target scenario, aggregated into one result. */
@Entity
@Table(name = "experiments")
public class Experiment {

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
	private ScanStatus status = ScanStatus.QUEUED;

	@Column(nullable = false)
	private int progress;

	@Column(length = 200)
	private String phase;

	@Lob
	@Column(name = "options_json")
	private String optionsJson;

	@Lob
	@Column(name = "scenarios_json", nullable = false)
	private String scenariosJson;

	@Lob
	@Column(name = "restore_scenario_json")
	private String restoreScenarioJson;

	@Lob
	@Column(name = "aggregate_json")
	private String aggregateJson;

	@Column(name = "error_message", length = 1000)
	private String errorMessage;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt = Instant.now();

	@Column(name = "started_at")
	private Instant startedAt;

	@Column(name = "finished_at")
	private Instant finishedAt;

	protected Experiment() {
	}

	public Experiment(Long ownerUserId, Long targetId, String name, String optionsJson, String scenariosJson,
			String restoreScenarioJson) {
		this.ownerUserId = ownerUserId;
		this.targetId = targetId;
		this.name = name;
		this.optionsJson = optionsJson;
		this.scenariosJson = scenariosJson;
		this.restoreScenarioJson = restoreScenarioJson;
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

	public String getScenariosJson() {
		return scenariosJson;
	}

	public String getRestoreScenarioJson() {
		return restoreScenarioJson;
	}

	public String getAggregateJson() {
		return aggregateJson;
	}

	public void setAggregateJson(String aggregateJson) {
		this.aggregateJson = aggregateJson;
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
