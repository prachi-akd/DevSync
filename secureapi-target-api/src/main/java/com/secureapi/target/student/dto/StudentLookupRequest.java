package com.secureapi.target.student.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import java.util.UUID;

/** Body-based lookup: exactly one of {@code studentId} or {@code publicId} must be supplied. */
public record StudentLookupRequest(
		@Schema(description = "Integer student ID", example = "101") Long studentId,
		@Schema(description = "Student UUID") UUID publicId) {

	@AssertTrue(message = "exactly one of studentId or publicId is required")
	@Schema(hidden = true)
	public boolean isExactlyOneIdentifier() {
		return (studentId == null) != (publicId == null);
	}
}
