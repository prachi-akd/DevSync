package com.secureapi.scanner.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EvidenceRedactorTest {

	private static final String JWT = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhbGljZSJ9.c2lnbmF0dXJlLXZhbHVl";

	@Test
	void masksAuthorizationHeaderAndSecretsInBodies() {
		TestRequest request = TestRequest.of("POST", "https://api.example/login", JWT,
				"{\"username\":\"alice\",\"password\":\"Alice@12345\",\"nested\":{\"accessToken\":\"abc\"}}");

		String evidence = EvidenceRedactor.request(request);

		assertThat(evidence).contains("Authorization: Bearer ***REDACTED***").contains("\"username\" : \"alice\"");
		assertThat(evidence).doesNotContain(JWT).doesNotContain("Alice@12345").doesNotContain("\"abc\"");
		assertThat(request.toString()).doesNotContain(JWT);
	}

	@Test
	void masksTokensInResponsesAndPlainText() {
		HttpExchange exchange = new HttpExchange(TestRequest.of("GET", "https://x", null, null), 200,
				"application/json", "{\"data\":{\"token\":\"" + JWT + "\"},\"note\":\"Bearer " + JWT + "\"}", 3, null);
		assertThat(EvidenceRedactor.response(exchange)).doesNotContain(JWT).startsWith("HTTP 200");
		assertThat(EvidenceRedactor.body("token was " + JWT)).isEqualTo("token was ***REDACTED***");
	}
}
