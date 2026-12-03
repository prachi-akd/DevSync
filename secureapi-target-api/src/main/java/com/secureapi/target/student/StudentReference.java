package com.secureapi.target.student;

import com.secureapi.target.common.BadRequestException;
import java.util.UUID;
import java.util.regex.Pattern;

/** A student identifier supplied by a client: either the integer {@code id} or the UUID {@code publicId}. */
public sealed interface StudentReference {

	Pattern NUMERIC = Pattern.compile("\\d{1,18}");

	record ById(long id) implements StudentReference {
	}

	record ByPublicId(UUID publicId) implements StudentReference {
	}

	static StudentReference parse(String raw) {
		if (raw == null || raw.isBlank()) {
			throw new BadRequestException("Student identifier is required");
		}
		String value = raw.trim();
		if (NUMERIC.matcher(value).matches()) {
			return new ById(Long.parseLong(value));
		}
		try {
			return new ByPublicId(UUID.fromString(value));
		}
		catch (IllegalArgumentException ex) {
			throw new BadRequestException("Student identifier must be an integer id or a UUID");
		}
	}
}
