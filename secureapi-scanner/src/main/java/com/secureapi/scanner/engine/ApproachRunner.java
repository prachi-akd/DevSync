package com.secureapi.scanner.engine;

import com.secureapi.scanner.account.AccountAuthenticationException;
import com.secureapi.scanner.account.AccountRole;
import com.secureapi.scanner.account.AccountSession;
import com.secureapi.scanner.account.TargetAccount;
import com.secureapi.scanner.account.TargetAccountRepository;
import com.secureapi.scanner.account.TargetSessionFactory;
import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.config.ScannerProperties;
import com.secureapi.scanner.discovery.ResourceHarvester;
import com.secureapi.scanner.engine.generation.BaselineTestGenerator;
import com.secureapi.scanner.engine.generation.GeneratedTests;
import com.secureapi.scanner.engine.generation.OwnershipAwareTestGenerator;
import com.secureapi.scanner.engine.test.TestCase;
import com.secureapi.scanner.engine.test.TestOutcome;
import com.secureapi.scanner.evaluation.RunEvaluationService;
import com.secureapi.scanner.http.HttpExecutor;
import com.secureapi.scanner.ownership.OwnershipAnalyzer;
import com.secureapi.scanner.ownership.OwnershipGraph;
import com.secureapi.scanner.ownership.OwnershipSource;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.scan.ScanOptions;
import com.secureapi.scanner.scan.ScanRun;
import com.secureapi.scanner.scan.ScanRunRepository;
import com.secureapi.scanner.scan.ScanStatus;
import com.secureapi.scanner.spec.ApiEndpointRepository;
import com.secureapi.scanner.spec.EndpointAction;
import com.secureapi.scanner.target.Target;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Runs one approach end to end: prepare the target, authenticate, harvest, generate, execute and
 * evaluate. Each run uses a fresh {@link ScanContext} and request ledger so approaches are measured
 * independently.
 */
@Component
public class ApproachRunner {

	private static final Logger log = LoggerFactory.getLogger(ApproachRunner.class);

	private final ApiEndpointRepository endpoints;
	private final TargetAccountRepository accounts;
	private final TargetSessionFactory sessionFactory;
	private final HttpExecutor http;
	private final LabClient lab;
	private final ResourceHarvester harvester;
	private final OwnershipAnalyzer ownershipAnalyzer;
	private final BaselineTestGenerator baselineGenerator;
	private final OwnershipAwareTestGenerator ownershipAwareGenerator;
	private final TestExecutor executor;
	private final RunEvaluationService evaluation;
	private final ScanRunRepository runs;
	private final ScanProgress progress;
	private final ScanCancellation cancellation;
	private final int defaultMaxRequests;

	public ApproachRunner(ApiEndpointRepository endpoints, TargetAccountRepository accounts,
			TargetSessionFactory sessionFactory, HttpExecutor http, LabClient lab, ResourceHarvester harvester,
			OwnershipAnalyzer ownershipAnalyzer, BaselineTestGenerator baselineGenerator,
			OwnershipAwareTestGenerator ownershipAwareGenerator, TestExecutor executor, RunEvaluationService evaluation,
			ScanRunRepository runs, ScanProgress progress, ScanCancellation cancellation, ScannerProperties properties) {
		this.endpoints = endpoints;
		this.accounts = accounts;
		this.sessionFactory = sessionFactory;
		this.http = http;
		this.lab = lab;
		this.harvester = harvester;
		this.ownershipAnalyzer = ownershipAnalyzer;
		this.baselineGenerator = baselineGenerator;
		this.ownershipAwareGenerator = ownershipAwareGenerator;
		this.executor = executor;
		this.evaluation = evaluation;
		this.runs = runs;
		this.progress = progress;
		this.cancellation = cancellation;
		this.defaultMaxRequests = properties.engine().maxRequestsPerScan();
	}

	public ScanRun run(Long scanId, Target target, ScanOptions options, ScanApproach approach, ScanProgress.Band band) {
		long started = System.currentTimeMillis();
		ScanRun run = runs.save(new ScanRun(scanId, approach));
		List<String> notes = new ArrayList<>();
		int maxRequests = options.maxRequests() != null ? options.maxRequests() : defaultMaxRequests;
		ScanContext ctx = new ScanContext(target, endpoints.findAllByTargetIdOrderByPathAscMethodAsc(target.getId()),
				options, new RequestLedger(maxRequests), http);
		String label = approach == ScanApproach.BASELINE ? "Baseline" : "Ownership-aware";
		JsonNode groundTruth = null;
		try {
			progress.update(scanId, band.at(0), label + ": preparing target");
			openControlSession(ctx, notes);
			if (options.resetBeforeRun()) {
				if (!lab.reset(ctx)) {
					notes.add("Target was not reset before the run (no reset endpoint or control account)");
				}
			}
			groundTruth = lab.groundTruth(ctx).orElse(null);
			if (groundTruth == null) {
				notes.add("No ground truth available; detection metrics are not computed");
			}

			progress.update(scanId, band.at(0.05), label + ": authenticating test accounts");
			ctx.setTestSessions(openTestSessions(ctx));
			cancellation.check(scanId);

			progress.update(scanId, band.at(0.1), label + ": harvesting objects");
			ctx.setObservations(harvester.harvest(ctx));
			cancellation.check(scanId);

			OwnershipGraph graph = null;
			GeneratedTests generated;
			if (approach == ScanApproach.OWNERSHIP_AWARE) {
				progress.update(scanId, band.at(0.15), label + ": analysing ownership");
				JsonNode metadata = options.ownershipSources().contains(OwnershipSource.TARGET_METADATA)
						? lab.ownershipMetadata(ctx).orElse(null) : null;
				graph = ownershipAnalyzer.analyze(target.getId(), ctx.testSessions(), ctx.observations(), metadata,
						options.ownershipSources(), options.trustObservedAccess());
				run.setOwnershipSummaryJson(Json.write(OwnershipAnalyzer.summarize(graph)));
				notes.addAll(graph.notes());
				generated = ownershipAwareGenerator.generate(ctx, graph);
			}
			else {
				generated = baselineGenerator.generate(ctx);
			}
			run.setGeneration(generated.candidates(), generated.prunedLegitimate(), generated.tests().size());
			runs.save(run);

			ScanStatus status = executeTests(ctx, run, generated.tests(), graph, band, label, notes);
			if (ctx.canReset() && generated.tests().stream().anyMatch(TestCase::isMutating)) {
				lab.reset(ctx);
			}
			run.setStatus(status);
		}
		catch (RequestBudgetExceededException ex) {
			notes.add(ex.getMessage() + " during setup");
			run.setStatus(ScanStatus.PARTIAL);
		}
		catch (ScanCancelledException ex) {
			run.setStatus(ScanStatus.CANCELLED);
			finish(run, ctx, started, notes, groundTruth);
			throw ex;
		}
		catch (RuntimeException ex) {
			run.setStatus(ScanStatus.FAILED);
			notes.add("Run failed: " + ex.getMessage());
			finish(run, ctx, started, notes, groundTruth);
			throw ex;
		}
		progress.update(scanId, band.at(0.97), label + ": evaluating");
		finish(run, ctx, started, notes, groundTruth);
		return run;
	}

	private ScanStatus executeTests(ScanContext ctx, ScanRun run, List<TestCase> tests, OwnershipGraph graph,
			ScanProgress.Band band, String label, List<String> notes) {
		int executed = 0;
		int vulnerable = 0;
		int inconclusive = 0;
		int errors = 0;
		ScanStatus status = ScanStatus.COMPLETED;
		boolean isolate = ctx.options().isolateMutatingTests() && ctx.canReset();
		try {
			for (TestCase tc : tests) {
				cancellation.check(run.getScanId());
				if (tc.isMutating() && isolate) {
					lab.reset(ctx);
				}
				TestOutcome outcome = executor.execute(ctx, run, tc, graph, executed + 1);
				executed++;
				switch (outcome.verdict()) {
					case VULNERABLE -> vulnerable++;
					case INCONCLUSIVE -> inconclusive++;
					case ERROR -> errors++;
					case NOT_VULNERABLE -> {
					}
				}
				if (executed % 5 == 0 || executed == tests.size()) {
					progress.update(run.getScanId(), band.at(0.2 + 0.75 * executed / Math.max(1, tests.size())),
							label + ": executed " + executed + "/" + tests.size() + " tests");
				}
			}
		}
		catch (RequestBudgetExceededException ex) {
			notes.add(ex.getMessage() + "; " + (tests.size() - executed) + " tests not executed");
			status = ScanStatus.PARTIAL;
		}
		finally {
			run.setResults(executed, vulnerable, inconclusive, errors);
		}
		return status;
	}

	private void finish(ScanRun run, ScanContext ctx, long started, List<String> notes, JsonNode groundTruth) {
		RequestLedger.Snapshot requests = ctx.ledger().snapshot();
		run.setRequests(requests.discovery(), requests.test(), requests.verification(), requests.control());
		run.setDurationMs(System.currentTimeMillis() - started);
		run.setGroundTruthJson(groundTruth == null ? null : Json.write(groundTruth));
		run.setFinishedAt(Instant.now());
		run.setNotes(Json.write(notes));
		if (run.getStatus() == ScanStatus.COMPLETED || run.getStatus() == ScanStatus.PARTIAL) {
			Set<String> usernames = ctx.testSessions().stream().map(AccountSession::username)
					.filter(u -> u != null).collect(Collectors.toSet());
			Set<EndpointAction> actions = EnumSet.noneOf(EndpointAction.class);
			ctx.scannableEndpoints().forEach(e -> {
				if (e.getAction() != EndpointAction.OTHER) {
					actions.add(e.getAction());
				}
			});
			evaluation.evaluate(run, groundTruth, usernames, actions, requests);
		}
		runs.save(run);
	}

	private void openControlSession(ScanContext ctx, List<String> notes) {
		Long controlId = ctx.target().getControlAccountId();
		if (controlId == null) {
			return;
		}
		accounts.findByIdAndTargetId(controlId, ctx.target().getId()).ifPresent(account -> {
			try {
				ctx.setControlSession(sessionFactory.open(ctx.target(), account,
						r -> ctx.send(r, RequestPurpose.CONTROL)));
			}
			catch (AccountAuthenticationException ex) {
				notes.add("Control account unavailable: " + ex.getMessage());
				log.warn("Control account {} of target {} could not authenticate: {}", controlId, ctx.target().getId(),
						ex.getMessage());
			}
		});
	}

	private List<AccountSession> openTestSessions(ScanContext ctx) {
		List<TargetAccount> testAccounts = accounts.findAllByTargetIdAndRoleOrderByIdAsc(ctx.target().getId(),
				AccountRole.TEST_USER);
		if (testAccounts.size() < 2) {
			throw new ScanSetupException("At least two test accounts are required for cross-account testing");
		}
		List<AccountSession> sessions = new ArrayList<>();
		for (TargetAccount account : testAccounts) {
			sessions.add(sessionFactory.open(ctx.target(), account, r -> ctx.send(r, RequestPurpose.DISCOVERY)));
		}
		return sessions;
	}
}
