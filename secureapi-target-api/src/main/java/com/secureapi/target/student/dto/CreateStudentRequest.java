package com.secureapi.target.student.dto;

import com.secureapi.target.student.StudentDetails;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateStudentRequest(
		@NotBlank @Size(max = 120) String fullName,
		@NotBlank @Email @Size(max = 160) String email,
		@NotBlank @Size(max = 80) String department,
		@Min(1990) @Max(2100) Integer enrollmentYear,
		@DecimalMin("0.00") @DecimalMax("10.00") BigDecimal gpa,
		@Schema(description = "Owner user ID. Defaults to the caller; only admins may assign another owner.")
		Long ownerId) {

	public StudentDetails toDetails() {
		return new StudentDetails(fullName, email, department, enrollmentYear, gpa);
	}
}
