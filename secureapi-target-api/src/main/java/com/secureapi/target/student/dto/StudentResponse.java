package com.secureapi.target.student.dto;

import com.secureapi.target.student.Student;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StudentResponse(
		Long id,
		UUID publicId,
		String fullName,
		String email,
		String department,
		Integer enrollmentYear,
		BigDecimal gpa,
		Long ownerId,
		Instant createdAt,
		Instant updatedAt) {

	public static StudentResponse from(Student student) {
		return new StudentResponse(student.getId(), student.getPublicId(), student.getFullName(), student.getEmail(),
				student.getDepartment(), student.getEnrollmentYear(), student.getGpa(), student.getOwner().getId(),
				student.getCreatedAt(), student.getUpdatedAt());
	}
}
