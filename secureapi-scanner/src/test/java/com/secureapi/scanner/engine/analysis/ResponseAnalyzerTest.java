package com.secureapi.scanner.engine.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.http.HttpExchange;
import com.secureapi.scanner.http.TestRequest;
import org.junit.jupiter.api.Test;

class ResponseAnalyzerTest {

	private final ResponseAnalyzer analyzer = new ResponseAnalyzer();

	private static HttpExchange response(int status, String body) {
		return new HttpExchange(TestRequest.of("GET", "http://t/x", null, null), status, "application/json", body, 1,
				status < 0 ? "ConnectException" : null);
	}

	@Test
	void recognisesDenialsHiddenBehindSuccessStatus() {
		assertThat(analyzer.classify(response(200, "{\"success\":false,\"error\":\"FORBIDDEN\"}")))
				.isEqualTo(ResponseClass.SOFT_DENIAL);
		assertThat(analyzer.classify(response(200, "{\"message\":\"Access denied for this record\"}")))
				.isEqualTo(ResponseClass.SOFT_DENIAL);
		assertThat(analyzer.classify(response(200, "{\"id\":101,\"fullName\":\"Ann\",\"ownerId\":1}")))
				.isEqualTo(ResponseClass.SUCCESS);
		assertThat(analyzer.classify(response(204, ""))).isEqualTo(ResponseClass.SUCCESS);
	}

	@Test
	void classifiesErrorStatuses() {
		assertThat(analyzer.classify(response(403, "{}"))).isEqualTo(ResponseClass.DENIED);
		assertThat(analyzer.classify(response(401, "{}"))).isEqualTo(ResponseClass.DENIED);
		assertThat(analyzer.classify(response(404, "{}"))).isEqualTo(ResponseClass.NOT_FOUND);
		assertThat(analyzer.classify(response(400, "{}"))).isEqualTo(ResponseClass.CLIENT_ERROR);
		assertThat(analyzer.classify(response(500, "{}"))).isEqualTo(ResponseClass.SERVER_ERROR);
		assertThat(analyzer.classify(response(-1, null))).isEqualTo(ResponseClass.NETWORK_ERROR);
	}

	@Test
	void extractsObjectsFromArraysAndWrappers() {
		assertThat(analyzer.extractObjects(Json.read("[{\"id\":1},{\"id\":2},3]"))).hasSize(2);
		assertThat(analyzer.extractObjects(Json.read("{\"content\":[{\"id\":1}],\"totalElements\":1}"))).hasSize(1);
		assertThat(analyzer.extractObjects(Json.read("{\"id\":1}"))).hasSize(1);
		assertThat(analyzer.extractObjects(null)).isEmpty();
	}
}
