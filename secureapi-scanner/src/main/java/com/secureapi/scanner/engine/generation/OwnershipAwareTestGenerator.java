package com.secureapi.scanner.engine.generation;

import com.secureapi.scanner.account.AccountSession;
import com.secureapi.scanner.engine.ScanContext;
import com.secureapi.scanner.engine.test.Expectation;
import com.secureapi.scanner.engine.test.TestCase;
import com.secureapi.scanner.engine.test.TestRequestFactory;
import com.secureapi.scanner.identifier.ObjectIdentifier;
import com.secureapi.scanner.ownership.AccessDecision;
import com.secureapi.scanner.ownership.OwnershipGraph;
import com.secureapi.scanner.ownership.ResourceObject;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.spec.ApiEndpoint;
import com.secureapi.scanner.spec.EndpointAction;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Proposed approach: for every attacker and every known object, ask the ownership graph whether the
 * attacker is legitimately authorized. Legitimate combinations are pruned (they cannot be BOLA and
 * would otherwise become false positives); unauthorized and unknown ones are tested. Collection
 * endpoints get one exposure test per account and creation endpoints one owner-assignment test per
 * foreign account.
 */
@Component
public class OwnershipAwareTestGenerator {

	public GeneratedTests generate(ScanContext ctx, OwnershipGraph graph) {
		List<TestCase> tests = new ArrayList<>();
		int candidates = 0;
		int pruned = 0;
		for (ApiEndpoint e : ctx.scannableEndpoints()) {
			for (AccountSession attacker : ctx.testSessions()) {
				switch (e.getAction()) {
					case LIST -> {
						candidates++;
						tests.add(new TestCase(ScanApproach.OWNERSHIP_AWARE, e, EndpointAction.LIST, null, null, attacker,
								null, e.getResourcePath(), null, null, Expectation.DENY,
								"Collection must not expose objects " + attacker.label() + " may not access"));
					}
					case CREATE -> {
						if (e.ownerReferences().isEmpty()) {
							continue;
						}
						for (AccountSession victim : ctx.testSessions()) {
							if (victim.accountId().equals(attacker.accountId()) || victim.identity() == null) {
								continue;
							}
							candidates++;
							tests.add(new TestCase(ScanApproach.OWNERSHIP_AWARE, e, EndpointAction.CREATE,
									e.ownerReferences().get(0), victim.identity(), attacker, victim, e.getResourcePath(),
									null, null, Expectation.DENY,
									attacker.label() + " may not create objects owned by " + victim.label()));
						}
					}
					case READ, UPDATE, PATCH, DELETE -> {
						for (ResourceObject object : graph.objects(e.getResourcePath())) {
							AccessDecision decision = graph.decide(attacker, object, e.getAction());
							if (decision == AccessDecision.LEGITIMATE) {
								candidates++;
								pruned++;
								continue;
							}
							AccountSession victim = ctx.session(object.ownerAccountId()).orElse(null);
							for (String value : values(ctx, object)) {
								Optional<ObjectIdentifier> id = TestRequestFactory.identifierFor(e, value);
								if (id.isEmpty()) {
									continue;
								}
								candidates++;
								tests.add(new TestCase(ScanApproach.OWNERSHIP_AWARE, e, e.getAction(), id.get(), value,
										attacker, victim, e.getResourcePath(), object.id(), object.uuid(),
										decision == AccessDecision.NOT_LEGITIMATE ? Expectation.DENY : Expectation.UNKNOWN,
										rationale(attacker, object, decision)));
							}
						}
					}
					default -> {
					}
				}
			}
		}
		tests.sort(TestOrdering.EXECUTION);
		return new GeneratedTests(tests, candidates, pruned);
	}

	private static List<String> values(ScanContext ctx, ResourceObject object) {
		List<String> values = new ArrayList<>();
		values.add(object.id());
		if (object.uuid() != null && ctx.options().testUuidVariants()) {
			values.add(object.uuid());
		}
		return values;
	}

	private static String rationale(AccountSession attacker, ResourceObject object, AccessDecision decision) {
		String owner = object.hasKnownOwner() ? "owned by user " + object.ownerIdentity() + " (" + object.ownerSource()
				+ ")" : "owner unknown";
		return switch (decision) {
			case NOT_LEGITIMATE -> attacker.label() + " has no grant on object " + object.id() + ", " + owner;
			case UNKNOWN -> "Authorization of " + attacker.label() + " on object " + object.id() + " unknown, " + owner;
			case LEGITIMATE -> "legitimate";
		};
	}
}
