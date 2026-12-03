package com.secureapi.scanner.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/**
 * A test account on a target API. Passwords and static tokens are stored AES-GCM encrypted and are
 * never returned by the API or written to logs.
 */
@Entity
@Table(name = "target_accounts",
		uniqueConstraints = @UniqueConstraint(name = "uk_account_target_label", columnNames = { "target_id", "label" }))
public class TargetAccount {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "target_id", nullable = false, updatable = false)
	private Long targetId;

	@Column(nullable = false, length = 60)
	private String label;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private AccountRole role;

	@Enumerated(EnumType.STRING)
	@Column(name = "auth_type", nullable = false, length = 16)
	private AccountAuthType authType;

	@Column(length = 120)
	private String username;

	@Column(name = "password_encrypted", length = 1000)
	private String passwordEncrypted;

	@Column(name = "token_encrypted", length = 8000)
	private String tokenEncrypted;

	@Column(name = "resolved_identity", length = 120)
	private String resolvedIdentity;

	@Column(name = "last_verified_at")
	private Instant lastVerifiedAt;

	@Column(name = "last_verification_error", length = 300)
	private String lastVerificationError;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected TargetAccount() {
	}

	public TargetAccount(Long targetId) {
		this.targetId = targetId;
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}

	public void recordVerification(String identity, String error) {
		this.lastVerifiedAt = Instant.now();
		this.resolvedIdentity = identity;
		this.lastVerificationError = error;
	}

	public Long getId() {
		return id;
	}

	public Long getTargetId() {
		return targetId;
	}

	public String getLabel() {
		return label;
	}

	public void setLabel(String label) {
		this.label = label;
	}

	public AccountRole getRole() {
		return role;
	}

	public void setRole(AccountRole role) {
		this.role = role;
	}

	public AccountAuthType getAuthType() {
		return authType;
	}

	public void setAuthType(AccountAuthType authType) {
		this.authType = authType;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPasswordEncrypted() {
		return passwordEncrypted;
	}

	public void setPasswordEncrypted(String passwordEncrypted) {
		this.passwordEncrypted = passwordEncrypted;
	}

	public String getTokenEncrypted() {
		return tokenEncrypted;
	}

	public void setTokenEncrypted(String tokenEncrypted) {
		this.tokenEncrypted = tokenEncrypted;
	}

	public String getResolvedIdentity() {
		return resolvedIdentity;
	}

	public Instant getLastVerifiedAt() {
		return lastVerifiedAt;
	}

	public String getLastVerificationError() {
		return lastVerificationError;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
