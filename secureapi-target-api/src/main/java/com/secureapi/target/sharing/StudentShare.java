package com.secureapi.target.sharing;

import com.secureapi.target.student.Student;
import com.secureapi.target.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Grants a non-owner user access to a student record. */
@Entity
@Table(name = "student_shares",
		uniqueConstraints = @UniqueConstraint(name = "uk_share_student_user", columnNames = { "student_id", "user_id" }))
public class StudentShare {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "student_id", nullable = false)
	private Student student;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private AppUser sharedWith;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private SharePermission permission;

	protected StudentShare() {
	}

	public StudentShare(Student student, AppUser sharedWith, SharePermission permission) {
		this.student = student;
		this.sharedWith = sharedWith;
		this.permission = permission;
	}

	public Long getId() {
		return id;
	}

	public Student getStudent() {
		return student;
	}

	public AppUser getSharedWith() {
		return sharedWith;
	}

	public SharePermission getPermission() {
		return permission;
	}

	public void setPermission(SharePermission permission) {
		this.permission = permission;
	}
}
