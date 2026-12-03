package com.secureapi.scanner.ownership.declaration;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Researcher-supplied ownership of one object: who owns it and who it is shared with. */
@Entity
@Table(name = "ownership_declarations", uniqueConstraints = @UniqueConstraint(name = "uk_declaration_object",
		columnNames = { "target_id", "resource_path", "object_id" }))
public class OwnershipDeclaration {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "target_id", nullable = false, updatable = false)
	private Long targetId;

	@Column(name = "resource_path", nullable = false, length = 500)
	private String resourcePath;

	@Column(name = "object_id", nullable = false, length = 120)
	private String objectId;

	@Column(name = "owner_account_id")
	private Long ownerAccountId;

	@Convert(converter = GrantDeclarationListConverter.class)
	@Column(name = "grants", length = 4000)
	private List<GrantDeclaration> grants = new ArrayList<>();

	@Column(length = 500)
	private String note;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected OwnershipDeclaration() {
	}

	public OwnershipDeclaration(Long targetId) {
		this.targetId = targetId;
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public Long getTargetId() {
		return targetId;
	}

	public String getResourcePath() {
		return resourcePath;
	}

	public void setResourcePath(String resourcePath) {
		this.resourcePath = resourcePath;
	}

	public String getObjectId() {
		return objectId;
	}

	public void setObjectId(String objectId) {
		this.objectId = objectId;
	}

	public Long getOwnerAccountId() {
		return ownerAccountId;
	}

	public void setOwnerAccountId(Long ownerAccountId) {
		this.ownerAccountId = ownerAccountId;
	}

	public List<GrantDeclaration> getGrants() {
		return grants;
	}

	public void setGrants(List<GrantDeclaration> grants) {
		this.grants = new ArrayList<>(grants == null ? List.of() : grants);
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
