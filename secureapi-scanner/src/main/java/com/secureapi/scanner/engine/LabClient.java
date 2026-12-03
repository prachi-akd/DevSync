package com.secureapi.scanner.engine;

import com.secureapi.scanner.account.AccountSession;
import com.secureapi.scanner.engine.analysis.ResponseAnalyzer;
import com.secureapi.scanner.http.HttpExchange;
import com.secureapi.scanner.http.TestRequest;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Optional lab-control operations of a target (reset, ground truth, ownership metadata, scenario),
 * all performed with the control account and counted as {@link RequestPurpose#CONTROL}.
 */
@Component
public class LabClient {

	private final ResponseAnalyzer analyzer;

	public LabClient(ResponseAnalyzer analyzer) {
		this.analyzer = analyzer;
	}

	public boolean reset(ScanContext ctx) {
		if (!ctx.canReset()) {
			return false;
		}
		return send(ctx, "POST", ctx.target().getResetPath(), null).isSuccess();
	}

	public Optional<JsonNode> groundTruth(ScanContext ctx) {
		return fetch(ctx, ctx.target().getGroundTruthPath());
	}

	public Optional<JsonNode> ownershipMetadata(ScanContext ctx) {
		return fetch(ctx, ctx.target().getOwnershipMetadataPath());
	}

	public Optional<JsonNode> currentScenario(ScanContext ctx) {
		return fetch(ctx, ctx.target().getScenarioPath());
	}

	/** Applies an experiment scenario; returns the target's response or an error description. */
	public HttpExchange applyScenario(ScanContext ctx, String payload) {
		return send(ctx, "PUT", ctx.target().getScenarioPath(), payload);
	}

	private Optional<JsonNode> fetch(ScanContext ctx, String path) {
		if (path == null || ctx.controlSession().isEmpty()) {
			return Optional.empty();
		}
		HttpExchange exchange = send(ctx, "GET", path, null);
		return exchange.isSuccess() ? Optional.ofNullable(analyzer.parse(exchange)) : Optional.empty();
	}

	private HttpExchange send(ScanContext ctx, String method, String path, String body) {
		AccountSession control = ctx.controlSession()
				.orElseThrow(() -> new IllegalStateException("No control account configured"));
		return ctx.send(TestRequest.of(method, ctx.url(path), control.token(), body), RequestPurpose.CONTROL);
	}
}
