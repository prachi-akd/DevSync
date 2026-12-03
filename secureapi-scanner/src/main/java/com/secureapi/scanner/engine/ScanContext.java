package com.secureapi.scanner.engine;

import com.secureapi.scanner.account.AccountSession;
import com.secureapi.scanner.discovery.Observations;
import com.secureapi.scanner.http.HttpExchange;
import com.secureapi.scanner.http.HttpExecutor;
import com.secureapi.scanner.http.TestRequest;
import com.secureapi.scanner.scan.ScanOptions;
import com.secureapi.scanner.spec.ApiEndpoint;
import com.secureapi.scanner.spec.EndpointAction;
import com.secureapi.scanner.target.Target;
import com.secureapi.scanner.target.TargetUrls;
import java.util.List;
import java.util.Optional;

/** Everything one run of one approach needs. Created fresh per run so approaches cannot share state. */
public final class ScanContext {

	private final Target target;
	private final List<ApiEndpoint> endpoints;
	private final ScanOptions options;
	private final RequestLedger ledger;
	private final HttpExecutor http;
	private AccountSession controlSession;
	private List<AccountSession> testSessions = List.of();
	private Observations observations = new Observations();

	public ScanContext(Target target, List<ApiEndpoint> endpoints, ScanOptions options, RequestLedger ledger,
			HttpExecutor http) {
		this.target = target;
		this.endpoints = List.copyOf(endpoints);
		this.options = options;
		this.ledger = ledger;
		this.http = http;
	}

	public HttpExchange send(TestRequest request, RequestPurpose purpose) {
		ledger.charge(purpose);
		if (purpose != RequestPurpose.CONTROL && options.requestDelayMs() > 0) {
			try {
				Thread.sleep(options.requestDelayMs());
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
			}
		}
		return http.send(request);
	}

	public String url(String path) {
		return TargetUrls.join(target.getBaseUrl(), path);
	}

	/** Endpoints a scan may attack: testable, not excluded, and read-only unless mutating tests are enabled. */
	public List<ApiEndpoint> scannableEndpoints() {
		return endpoints.stream()
				.filter(ApiEndpoint::isScannable)
				.filter(e -> options.includeMutatingTests() || !e.getAction().isMutating())
				.toList();
	}

	public List<ApiEndpoint> allEndpoints() {
		return endpoints;
	}

	/** The canonical single-object GET for a resource, used for verification re-reads. */
	public Optional<ApiEndpoint> readEndpointFor(String resourcePath) {
		return endpoints.stream()
				.filter(e -> e.getAction() == EndpointAction.READ && e.isTestable())
				.filter(e -> resourcePath.equals(e.getResourcePath()))
				.filter(e -> e.pathIdentifier().isPresent())
				.findFirst();
	}

	public Optional<AccountSession> session(Long accountId) {
		if (accountId == null) {
			return Optional.empty();
		}
		return testSessions.stream().filter(s -> s.accountId().equals(accountId)).findFirst();
	}

	public boolean canReset() {
		return controlSession != null && target.getResetPath() != null;
	}

	public Target target() {
		return target;
	}

	public ScanOptions options() {
		return options;
	}

	public RequestLedger ledger() {
		return ledger;
	}

	public Optional<AccountSession> controlSession() {
		return Optional.ofNullable(controlSession);
	}

	void setControlSession(AccountSession controlSession) {
		this.controlSession = controlSession;
	}

	public List<AccountSession> testSessions() {
		return testSessions;
	}

	void setTestSessions(List<AccountSession> testSessions) {
		this.testSessions = List.copyOf(testSessions);
	}

	public Observations observations() {
		return observations;
	}

	void setObservations(Observations observations) {
		this.observations = observations;
	}
}
