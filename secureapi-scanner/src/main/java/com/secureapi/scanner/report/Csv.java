package com.secureapi.scanner.report;

import java.util.Arrays;
import java.util.List;

/** RFC 4180 CSV with protection against spreadsheet formula injection. */
final class Csv {

	private final StringBuilder sb = new StringBuilder();

	Csv row(List<?> cells) {
		for (int i = 0; i < cells.size(); i++) {
			if (i > 0) {
				sb.append(',');
			}
			sb.append(cell(cells.get(i)));
		}
		sb.append("\r\n");
		return this;
	}

	Csv row(Object... cells) {
		return row(Arrays.asList(cells));
	}

	static String cell(Object value) {
		if (value == null) {
			return "";
		}
		String s = String.valueOf(value);
		if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0 && !(value instanceof Number)) {
			s = "'" + s;
		}
		if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
			s = "\"" + s.replace("\"", "\"\"") + "\"";
		}
		return s;
	}

	@Override
	public String toString() {
		return sb.toString();
	}
}
