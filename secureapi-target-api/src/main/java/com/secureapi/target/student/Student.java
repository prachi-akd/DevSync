package com.secureapi.target.student;

import com.secureapi.target.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Student record. Identifiers are assigned by the application (not the database) so the seeded
 * dataset has stable, repeatable integer IDs and UUIDs across resets.
 */
@Entity
@Table(name = "students")
public class Student {

	@Id
	private Long id;

	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "public_id", nullable = false, unique = true, updatable = false, length = 36)
	private UUID publicId;

	@Column(name = "full_name", nullable = false, length = 120)
	private String fullName;

	@Column(nullable = false, length = 160)
	private String email;

	@Column(nullable = false, length = 80)
	private String department;

	@Column(name = "enrollment_year")
	private Integer enrollmentYear;

	@Column(precision = 4, scale = 2)
	private BigDecimal gpa;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "owner_id", nullable = false)
	private AppUser owner;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Student() {
	}

	public Student(Long id, UUID publicId, AppUser owner, StudentDetails details) {
		this.id = id;
		this.publicId = publicId;
		this.owner = owner;
		replaceDetails(details);
	}

	public void replaceDetails(StudentDetails details) {
		this.fullName = details.fullName();
		this.email = details.email();
		this.department = details.department();
		this.enrollmentYear = details.enrollmentYear();
		this.gpa = details.gpa();
	}

	public void applyPatch(StudentPatch patch) {
		if (patch.fullName() != null) {
			this.fullName = patch.fullName();
		}
		if (patch.email() != null) {
			this.email = patch.email();
		}
		if (patch.department() != null) {
			this.department = patch.department();
		}
		if (patch.enrollmentYear() != null) {
			this.enrollmentYear = patch.enrollmentYear();
		}
		if (patch.gpa() != null) {
			this.gpa = patch.gpa();
		}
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

	public boolean isOwnedBy(Long userId) {
		return owner.getId().equals(userId);
	}

	public Long getId() {
		return id;
	}

	public UUID getPublicId() {
		return publicId;
	}

	public String getFullName() {
		return fullName;
	}

	public String getEmail() {
		return email;
	}

	public String getDepartment() {
		return department;
	}

	public Integer getEnrollmentYear() {
		return enrollmentYear;
	}

	public BigDecimal getGpa() {
		return gpa;
	}

	public AppUser getOwner() {
		return owner;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
