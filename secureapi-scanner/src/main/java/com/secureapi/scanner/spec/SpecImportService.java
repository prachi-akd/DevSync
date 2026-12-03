package com.secureapi.scanner.spec;

import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.http.HttpExchange;
import com.secureapi.scanner.http.HttpExecutor;
import com.secureapi.scanner.http.TestRequest;
import com.secureapi.scanner.spec.dto.EndpointResponse;
import com.secureapi.scanner.spec.dto.SpecSummaryResponse;
import com.secureapi.scanner.spec.model.ParsedSpec;
import com.secureapi.scanner.spec.parse.SpecParser;
import com.secureapi.scanner.target.Target;
import com.secureapi.scanner.target.TargetDeletedEvent;
import com.secureapi.scanner.target.TargetService;
import com.secureapi.scanner.target.TargetUrls;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SpecImportService {

	private final TargetService targets;
	private final SpecParser parser;
	private final EndpointAnalyzer analyzer;
	private final ApiEndpointRepository endpoints;
	private final ApiSpecDocumentRepository documents;
	private final HttpExecutor http;

	public SpecImportService(TargetService targets, SpecParser parser, EndpointAnalyzer analyzer,
			ApiEndpointRepository endpoints, ApiSpecDocumentRepository documents, HttpExecutor http) {
		this.targets = targets;
		this.parser = parser;
		this.analyzer = analyzer;
		this.endpoints = endpoints;
		this.documents = documents;
		this.http = http;
	}

	/** Replaces the target's endpoints with those of the given specification. */
	public SpecSummaryResponse importContent(CurrentUser user, Long targetId, String content, String sourceName) {
		Target target = targets.requireAccessible(user, targetId);
		ParsedSpec spec = parser.parse(content);
		if (spec.endpoints().isEmpty()) {
			throw ApiException.unprocessable("The specification declares no operations");
		}
		List<ApiEndpoint> analyzed = analyzer.analyze(targetId, spec.endpoints(), controlPrefixes(target));
		endpoints.deleteAllByTargetId(targetId);
		endpoints.flush();
		endpoints.saveAll(analyzed);
		ApiSpecDocument document = documents.save(new ApiSpecDocument(targetId, spec.format(), spec.title(),
				spec.version(), spec.serverUrl(), sourceName, content, analyzed.size(), String.join("\n", spec.warnings())));
		return SpecSummaryResponse.from(document, analyzed.stream().filter(ApiEndpoint::isScannable).count());
	}

	public SpecSummaryResponse importFromUrl(CurrentUser user, Long targetId, String url) {
		Target target = targets.requireAccessible(user, targetId);
		String resolved = url.startsWith("/") ? TargetUrls.join(target.getBaseUrl(), url) : url;
		HttpExchange exchange = http.send(TestRequest.of("GET", resolved, null, null));
		if (exchange.isTransportError()) {
			throw ApiException.badRequest("Could not fetch specification: " + exchange.error());
		}
		if (!exchange.isSuccess()) {
			throw ApiException.badRequest("Fetching the specification returned HTTP " + exchange.status());
		}
		return importContent(user, targetId, exchange.body(), resolved);
	}

	@Transactional(readOnly = true)
	public SpecSummaryResponse latest(CurrentUser user, Long targetId) {
		targets.requireAccessible(user, targetId);
		ApiSpecDocument document = documents.findFirstByTargetIdOrderByImportedAtDesc(targetId)
				.orElseThrow(() -> ApiException.notFound("No specification imported yet"));
		long testable = endpoints.findAllByTargetIdOrderByPathAscMethodAsc(targetId).stream()
				.filter(ApiEndpoint::isScannable).count();
		return SpecSummaryResponse.from(document, testable);
	}

	@Transactional(readOnly = true)
	public String latestRaw(CurrentUser user, Long targetId) {
		targets.requireAccessible(user, targetId);
		return documents.findFirstByTargetIdOrderByImportedAtDesc(targetId).map(ApiSpecDocument::getRawContent)
				.orElseThrow(() -> ApiException.notFound("No specification imported yet"));
	}

	@Transactional(readOnly = true)
	public List<EndpointResponse> listEndpoints(CurrentUser user, Long targetId) {
		targets.requireAccessible(user, targetId);
		return endpoints.findAllByTargetIdOrderByPathAscMethodAsc(targetId).stream().map(EndpointResponse::from)
				.toList();
	}

	public EndpointResponse setExcluded(CurrentUser user, Long targetId, Long endpointId, boolean excluded) {
		targets.requireAccessible(user, targetId);
		ApiEndpoint endpoint = endpoints.findByIdAndTargetId(endpointId, targetId)
				.orElseThrow(() -> ApiException.notFound("Endpoint not found"));
		endpoint.setExcluded(excluded, "Excluded by user");
		return EndpointResponse.from(endpoints.save(endpoint));
	}

	@EventListener
	void onTargetDeleted(TargetDeletedEvent event) {
		endpoints.deleteAllByTargetId(event.targetId());
		documents.deleteAllByTargetId(event.targetId());
	}

	/**
	 * Directory prefixes of the configured lab-control endpoints (e.g. {@code /api/lab/reset} gives
	 * {@code /api/lab/}); operations under them are infrastructure, not test subjects.
	 */
	static Set<String> controlPrefixes(Target target) {
		Set<String> prefixes = new LinkedHashSet<>();
		Stream.of(target.getResetPath(), target.getGroundTruthPath(), target.getOwnershipMetadataPath(),
				target.getScenarioPath())
				.filter(p -> p != null && p.lastIndexOf('/') > 0)
				.forEach(p -> prefixes.add(p.substring(0, p.lastIndexOf('/') + 1)));
		return prefixes;
	}
}
