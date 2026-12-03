package com.secureapi.scanner.report;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReportEscapingTest {

	@Test
	void htmlEscapesTargetControlledData() {
		String html = Html.document("<t>").element("p", "<script>alert('x')</script>").end();
		assertThat(html).doesNotContain("<script>").contains("&lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt;");
		assertThat(html).contains("<title>&lt;t&gt;</title>");
	}

	@Test
	void csvQuotesAndNeutralisesFormulas() {
		assertThat(Csv.cell("=HYPERLINK(\"x\")")).isEqualTo("\"'=HYPERLINK(\"\"x\"\")\"");
		assertThat(Csv.cell("a,b")).isEqualTo("\"a,b\"");
		assertThat(Csv.cell(-3)).isEqualTo("-3");
		assertThat(Csv.cell(null)).isEmpty();
		assertThat(new Csv().row("a", null, 1).toString()).isEqualTo("a,,1\r\n");
	}
}
