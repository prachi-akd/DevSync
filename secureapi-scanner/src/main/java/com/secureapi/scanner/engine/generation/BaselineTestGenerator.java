package com.secureapi.scanner.engine.generation;

import com.secureapi.scanner.account.AccountSession;
import com.secureapi.scanner.discovery.ObservedObject;
import com.secureapi.scanner.discovery.Observations;
import com.secureapi.scanner.engine.ScanContext;
import com.secureapi.scanner.engine.test.Expectation;
import com.secureapi.scanner.engine.test.TestCase;
import com.secureapi.scanner.engine.test.TestRequestFactory;
import com.secureapi.scanner.identifier.IdentifierClassifier;
import com.secureapi.scanner.identifier.ObjectIdentifier;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.spec.ApiEndpoint;
import com.secureapi.scanner.spec.EndpointAction;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Conventional BOLA testing: take the identifiers found in user B's responses and replay every
 * identifier-bearing request with user A's token, optionally enumerating neighbouring integer IDs.
 * There is no notion of ownership or sharing, so every combination is attempted; collection
 * endpoints carry no identifier and are therefore not tested.
 */
@Component
public class BaselineTestGenerator {

	public GeneratedTests generate(ScanContext ctx) {
		List<TestCase> tests = new ArrayList<>();
		Set<String> dedup = new HashSet<>();
		Observations observations = ctx.observations();

		for (ApiEndpoint e : ctx.scannableEndpoints()) {
			if (e.getAction() == EndpointAction.LIST) {
				continue;
			}
			for (AccountSession attacker : ctx.testSessions()) {
				for (AccountSession victim : ctx.testSessions()) {
					if (victim.accountId().equals(attacker.accountId())) {
						continue;
					}
					if (e.getAction() == EndpointAction.CREATE) {
						addCreate(e, attacker, victim, tests, dedup);
						continue;
					}
					for (String value : victimValues(ctx, observations, e, victim)) {
						Optional<ObjectIdentifier> id = TestRequestFactory.identifierFor(e, value);
						if (id.isEmpty() || !dedup.add(e.getId() + "|" + attacker.accountId() + "|" + value)) {
							continue;
						}
						String canonical = observations.canonicalId(value);
						tests.add(new TestCase(ScanApproach.BASELINE, e, e.getAction(), id.get(), value, attacker, victim,
								e.getResourcePath(), canonical, IdentifierClassifier.looksLikeUuid(value) ? value : null,
								Expectation.DENY, "Identifier taken from " + victim.label() + "'s data, replayed as "
										+ attacker.label()));
					}
				}
			}
		}
		tests.sort(TestOrdering.EXECUTION);
		return new GeneratedTests(tests, tests.size(), 0);
	}

	private static void addCreate(ApiEndpoint e, AccountSession attacker, AccountSession victim, List<TestCase> tests,
			Set<String> dedup) {
		if (victim.identity() == null || e.ownerReferences().isEmpty()) {
			return;
		}
		if (!dedup.add(e.getId() + "|" + attacker.accountId() + "|" + victim.identity())) {
			return;
		}
		tests.add(new TestCase(ScanApproach.BASELINE, e, EndpointAction.CREATE, e.ownerReferences().get(0),
				victim.identity(), attacker, victim, e.getResourcePath(), null, null, Expectation.DENY,
				"Owner reference set to " + victim.label() + "'s user ID"));
	}

	/** IDs and UUIDs seen in the victim's listing, plus neighbouring integers if enabled. */
	private static Set<String> victimValues(ScanContext ctx, Observations observations, ApiEndpoint e,
			AccountSession victim) {
		Set<String> values = new LinkedHashSet<>();
		for (ObservedObject o : observations.seenBy(e.getResourcePath(), victim.accountId())) {
			if (o.id() != null) {
				values.add(o.id());
				if (ctx.options().neighborEnumeration() && IdentifierClassifier.looksLikeInteger(o.id())) {
					long n = Long.parseLong(o.id());
					values.add(String.valueOf(n - 1));
					values.add(String.valueOf(n + 1));
				}
			}
			if (o.uuid() != null && ctx.options().testUuidVariants()) {
				values.add(o.uuid());
			}
		}
		return values;
	}
}
