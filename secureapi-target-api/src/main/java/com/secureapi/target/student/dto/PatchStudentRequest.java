package com.secureapi.target.student.dto;

import com.secureapi.target.student.StudentPatch;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Partial update (PATCH); omitted fields are left unchanged. */
public record PatchStudentRequest(
		@Size(min = 1, max = 120) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String fullName,
		@Email @Size(min = 3, max = 160) String email,
		@Size(min = 1, max = 80) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String department,
		@Min(1990) @Max(2100) Integer enrollmentYear,
		@DecimalMin("0.00") @DecimalMax("10.00") BigDecimal gpa) {

	public StudentPatch toPatch() {
		return new StudentPatch(fullName, email, department, enrollmentYear, gpa);
	}
}
