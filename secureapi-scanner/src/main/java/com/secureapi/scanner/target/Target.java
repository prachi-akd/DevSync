package com.secureapi.scanner.target;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * A REST API under test. Holds how to authenticate test accounts, how to identify the account
 * behind a token, and optional lab-control endpoints used for controlled experiments.
 */
@Entity
@Table(name = "targets")
public class Target {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "owner_user_id", nullable = false, updatable = false)
	private Long ownerUserId;

	@Column(nullable = false, length = 120)
	private String name;

	@Column(name = "base_url", nullable = false, length = 500)
	private String baseUrl;

	@Column(length = 1000)
	private String description;

	@Column(name = "authorization_confirmed", nullable = false)
	private boolean authorizationConfirmed;

	@Column(name = "login_path", length = 300)
	private String loginPath;

	@Column(name = "login_username_field", length = 80)
	private String loginUsernameField;

	@Column(name = "login_password_field", length = 80)
	private String loginPasswordField;

	@Column(name = "token_json_path", length = 120)
	private String tokenJsonPath;

	@Column(name = "identity_path", length = 300)
	private String identityPath;

	@Column(name = "identity_id_field", length = 80)
	private String identityIdField;

	@Column(name = "reset_path", length = 300)
	private String resetPath;

	@Column(name = "ground_truth_path", length = 300)
	private String groundTruthPath;

	@Column(name = "ownership_metadata_path", length = 300)
	private String ownershipMetadataPath;

	@Column(name = "scenario_path", length = 300)
	private String scenarioPath;

	@Column(name = "control_account_id")
	private Long controlAccountId;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Target() {
	}

	public Target(Long ownerUserId) {
		this.ownerUserId = ownerUserId;
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
		updatedAt = createdAt;
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}

	public boolean hasLabControl() {
		return controlAccountId != null;
	}

	public Long getId() {
		return id;
	}

	public Long getOwnerUserId() {
		return ownerUserId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getBaseUrl() {
		return baseUrl;
	}

	public void setBaseUrl(String baseUrl) {
		this.baseUrl = baseUrl;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public boolean isAuthorizationConfirmed() {
		return authorizationConfirmed;
	}

	public void setAuthorizationConfirmed(boolean authorizationConfirmed) {
		this.authorizationConfirmed = authorizationConfirmed;
	}

	public String getLoginPath() {
		return loginPath;
	}

	public void setLoginPath(String loginPath) {
		this.loginPath = loginPath;
	}

	public String getLoginUsernameField() {
		return loginUsernameField;
	}

	public void setLoginUsernameField(String loginUsernameField) {
		this.loginUsernameField = loginUsernameField;
	}

	public String getLoginPasswordField() {
		return loginPasswordField;
	}

	public void setLoginPasswordField(String loginPasswordField) {
		this.loginPasswordField = loginPasswordField;
	}

	public String getTokenJsonPath() {
		return tokenJsonPath;
	}

	public void setTokenJsonPath(String tokenJsonPath) {
		this.tokenJsonPath = tokenJsonPath;
	}

	public String getIdentityPath() {
		return identityPath;
	}

	public void setIdentityPath(String identityPath) {
		this.identityPath = identityPath;
	}

	public String getIdentityIdField() {
		return identityIdField;
	}

	public void setIdentityIdField(String identityIdField) {
		this.identityIdField = identityIdField;
	}

	public String getResetPath() {
		return resetPath;
	}

	public void setResetPath(String resetPath) {
		this.resetPath = resetPath;
	}

	public String getGroundTruthPath() {
		return groundTruthPath;
	}

	public void setGroundTruthPath(String groundTruthPath) {
		this.groundTruthPath = groundTruthPath;
	}

	public String getOwnershipMetadataPath() {
		return ownershipMetadataPath;
	}

	public void setOwnershipMetadataPath(String ownershipMetadataPath) {
		this.ownershipMetadataPath = ownershipMetadataPath;
	}

	public String getScenarioPath() {
		return scenarioPath;
	}

	public void setScenarioPath(String scenarioPath) {
		this.scenarioPath = scenarioPath;
	}

	public Long getControlAccountId() {
		return controlAccountId;
	}

	public void setControlAccountId(Long controlAccountId) {
		this.controlAccountId = controlAccountId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
