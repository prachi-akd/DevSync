package com.secureapi.target.student;

import java.math.BigDecimal;

/** Partial update; {@code null} fields are left unchanged. */
public record StudentPatch(String fullName, String email, String department, Integer enrollmentYear,
		BigDecimal gpa) {

	public boolean isEmpty() {
		return fullName == null && email == null && department == null && enrollmentYear == null && gpa == null;
	}
}
