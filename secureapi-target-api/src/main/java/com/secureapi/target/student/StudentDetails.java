package com.secureapi.target.student;

import java.math.BigDecimal;

/** Complete set of mutable student attributes (used for create and full replacement). */
public record StudentDetails(String fullName, String email, String department, Integer enrollmentYear,
		BigDecimal gpa) {
}
