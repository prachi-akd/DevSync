package com.secureapi.scanner.identifier;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Name and format heuristics for recognising object identifiers. */
public final class IdentifierClassifier {

	private static final Pattern UUID_VALUE = Pattern
			.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
	private static final Pattern INTEGER_VALUE = Pattern.compile("-?\\d{1,18}");

	private static final Set<String> EXACT_ID_NAMES = Set.of("id", "uuid", "guid", "identifier");

	private static final Set<String> OWNER_PREFIXES = Set.of("owner", "user", "createdby", "author", "account",
			"creator", "member");

	private IdentifierClassifier() {
	}

	/**
	 * {@code id}, {@code uuid}, camelCase {@code ...Id}/{@code ...Uuid}, or snake_case
	 * {@code ..._id}. Requiring the case boundary avoids words such as "valid" or "paid".
	 */
	public static boolean isIdentifierName(String name) {
		if (name == null || name.isBlank()) {
			return false;
		}
		String lower = name.toLowerCase(Locale.ROOT);
		return EXACT_ID_NAMES.contains(lower)
				|| name.endsWith("Id") || name.endsWith("ID") || name.endsWith("Uuid") || name.endsWith("UUID")
				|| lower.endsWith("_id") || lower.endsWith("_uuid") || lower.endsWith("-id");
	}

	public static IdentifierRole roleOf(String name) {
		String stem = stem(name).toLowerCase(Locale.ROOT).replace("_", "");
		return OWNER_PREFIXES.contains(stem) ? IdentifierRole.OWNER_REFERENCE : IdentifierRole.OBJECT_REFERENCE;
	}

	public static IdentifierType typeOf(String schemaType, String schemaFormat, String name) {
		if ("uuid".equalsIgnoreCase(schemaFormat)) {
			return IdentifierType.UUID;
		}
		if ("integer".equalsIgnoreCase(schemaType) || "number".equalsIgnoreCase(schemaType)) {
			return IdentifierType.INTEGER;
		}
		String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
		if (lower.endsWith("uuid") || lower.endsWith("guid")) {
			return IdentifierType.UUID;
		}
		return IdentifierType.STRING;
	}

	/** {@code studentId} becomes {@code student}; {@code owner_id} becomes {@code owner}. */
	public static String stem(String name) {
		if (name == null) {
			return "";
		}
		for (String suffix : new String[] { "Uuid", "UUID", "Id", "ID", "_uuid", "_id", "-id" }) {
			if (name.length() > suffix.length() && name.endsWith(suffix)) {
				return name.substring(0, name.length() - suffix.length());
			}
		}
		return name;
	}

	public static boolean looksLikeUuid(String value) {
		return value != null && UUID_VALUE.matcher(value).matches();
	}

	public static boolean looksLikeInteger(String value) {
		return value != null && INTEGER_VALUE.matcher(value).matches();
	}
}
