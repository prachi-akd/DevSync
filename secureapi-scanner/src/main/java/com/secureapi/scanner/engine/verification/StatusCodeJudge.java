package com.secureapi.scanner.engine.verification;

import com.secureapi.scanner.engine.analysis.ResponseClass;
import com.secureapi.scanner.engine.test.Confidence;
import com.secureapi.scanner.engine.test.TestOutcome;
import com.secureapi.scanner.engine.test.Verdict;
import com.secureapi.scanner.http.HttpExchange;
import org.springframework.stereotype.Component;

/**
 * The baseline's decision rule, as used by conventional identifier-manipulation tools: a 2xx answer
 * to a cross-account request is a vulnerability. Bodies are not inspected, so 2xx denials and
 * legitimately shared objects are reported too.
 */
@Component
public class StatusCodeJudge {

	public TestOutcome judge(HttpExchange exchange) {
		if (exchange.isTransportError()) {
			return TestOutcome.of(Verdict.ERROR, Confidence.LOW, ResponseClass.NETWORK_ERROR, exchange.error());
		}
		int status = exchange.status();
		if (exchange.isSuccess()) {
			return TestOutcome.of(Verdict.VULNERABLE, Confidence.LOW, ResponseClass.SUCCESS,
					"Cross-account request answered with HTTP " + status);
		}
		if (status >= 500) {
			return TestOutcome.of(Verdict.ERROR, Confidence.LOW, ResponseClass.SERVER_ERROR, "HTTP " + status);
		}
		ResponseClass rc = status == 401 || status == 403 ? ResponseClass.DENIED
				: status == 404 || status == 410 ? ResponseClass.NOT_FOUND : ResponseClass.CLIENT_ERROR;
		return TestOutcome.of(Verdict.NOT_VULNERABLE, Confidence.LOW, rc, "Rejected with HTTP " + status);
	}
}
