package com.secureapi.scanner.ownership;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.secureapi.scanner.account.AccountRole;
import com.secureapi.scanner.account.AccountSession;
import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.discovery.FieldDetector;
import com.secureapi.scanner.discovery.Observations;
import com.secureapi.scanner.discovery.ResourceDescriptor;
import com.secureapi.scanner.ownership.declaration.GrantDeclaration;
import com.secureapi.scanner.ownership.declaration.OwnershipDeclaration;
import com.secureapi.scanner.ownership.declaration.OwnershipDeclarationRepository;
import com.secureapi.scanner.spec.EndpointAction;
import com.secureapi.scanner.spec.OwnershipHintSource;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class OwnershipAnalyzerTest {

	private static final String RESOURCE = "/api/students";
	private static final AccountSession ALICE = session(10L, "alice", "1");
	private static final AccountSession BOB = session(20L, "bob", "2");
	private static final AccountSession CAROL = session(30L, "carol", "3");
	private static final List<AccountSession> SESSIONS = List.of(ALICE, BOB, CAROL);
	private static final Map<String, String> OWNERS = Map.of("101", "1", "102", "1", "201", "2", "202", "2");

	private final OwnershipDeclarationRepository declarations = mock(OwnershipDeclarationRepository.class);
	private final OwnershipAnalyzer analyzer = new OwnershipAnalyzer(declarations);

	private static AccountSession session(Long id, String name, String identity) {
		return new AccountSession(id, name, name, AccountRole.TEST_USER, "token-" + name, identity);
	}

	private static JsonNode student(String id) {
		return Json.read("{\"id\":" + id + ",\"publicId\":\"00000000-0000-4000-8000-000000000" + id
				+ "\",\"ownerId\":" + OWNERS.get(id) + ",\"fullName\":\"S " + id + "\"}");
	}

	/** Alice sees her own plus 202 (shared), Bob his own plus 102 (shared), Carol nothing. */
	private static Observations sharingObservations() {
		return observations(Map.of(ALICE.accountId(), List.of("101", "102", "202"), BOB.accountId(),
				List.of("201", "202", "102"), CAROL.accountId(), List.of()));
	}

	private static Observations observations(Map<Long, List<String>> visible) {
		Observations o = new Observations();
		ResourceDescriptor d = new ResourceDescriptor(RESOURCE, "id", "publicId", "ownerId",
				OwnershipHintSource.SPEC_EXTENSION);
		o.putDescriptor(d);
		o.putDetectedDescriptor(d);
		visible.forEach((account, ids) -> o.record(RESOURCE, account,
				ids.stream().map(id -> FieldDetector.read(d, student(id))).toList()));
		return o;
	}

	private OwnershipGraph analyze(Observations o, JsonNode metadata, Set<OwnershipSource> sources) {
		return analyzer.analyze(1L, SESSIONS, o, metadata, sources, true);
	}

	private static ResourceObject object(OwnershipGraph g, String id) {
		return g.find(RESOURCE, id).orElseThrow();
	}

	@Test
	void responseEvidenceIdentifiesOwnersAndObservedSharing() {
		OwnershipGraph g = analyze(sharingObservations(), null,
				EnumSet.of(OwnershipSource.SPECIFICATION, OwnershipSource.RESPONSE));

		assertThat(object(g, "101").ownerAccountId()).isEqualTo(ALICE.accountId());
		assertThat(g.decide(ALICE, object(g, "101"), EndpointAction.DELETE)).isEqualTo(AccessDecision.LEGITIMATE);
		assertThat(g.decide(BOB, object(g, "102"), EndpointAction.READ)).isEqualTo(AccessDecision.LEGITIMATE);
		assertThat(g.decide(BOB, object(g, "102"), EndpointAction.PATCH)).isEqualTo(AccessDecision.UNKNOWN);
		assertThat(g.decide(CAROL, object(g, "101"), EndpointAction.READ)).isEqualTo(AccessDecision.NOT_LEGITIMATE);
		assertThat(g.find(RESOURCE, "00000000-0000-4000-8000-000000000201")).contains(object(g, "201"));
	}

	@Test
	void overExposingCollectionsAreNotMistakenForSharing() {
		List<String> all = List.of("101", "102", "201", "202");
		Observations leaky = observations(Map.of(ALICE.accountId(), all, BOB.accountId(), all, CAROL.accountId(), all));

		OwnershipGraph g = analyze(leaky, null, EnumSet.of(OwnershipSource.SPECIFICATION, OwnershipSource.RESPONSE));

		assertThat(g.decide(BOB, object(g, "101"), EndpointAction.READ)).isEqualTo(AccessDecision.NOT_LEGITIMATE);
		assertThat(g.decide(CAROL, object(g, "202"), EndpointAction.READ)).isEqualTo(AccessDecision.NOT_LEGITIMATE);
		assertThat(g.notes()).anyMatch(n -> n.contains("see every object"));
	}

	@Test
	void targetMetadataGrantsAreAuthoritative() {
		JsonNode metadata = Json.read("""
				{"resources":[
				 {"pathTemplate":"/api/students/{id}","id":202,"ownerId":2,"sharedWith":[{"userId":1,"permission":"WRITE"}]},
				 {"pathTemplate":"/api/students/{id}","id":102,"ownerId":1,"sharedWith":[{"userId":2,"permission":"READ"}]},
				 {"pathTemplate":"/api/students/{id}","id":301,"ownerId":3,"sharedWith":[]}]}""");

		OwnershipGraph g = analyze(sharingObservations(), metadata, EnumSet.allOf(OwnershipSource.class));

		assertThat(g.decide(ALICE, object(g, "202"), EndpointAction.UPDATE)).isEqualTo(AccessDecision.LEGITIMATE);
		assertThat(g.decide(ALICE, object(g, "202"), EndpointAction.DELETE)).isEqualTo(AccessDecision.NOT_LEGITIMATE);
		assertThat(g.decide(BOB, object(g, "102"), EndpointAction.PATCH)).isEqualTo(AccessDecision.NOT_LEGITIMATE);
		assertThat(object(g, "301").ownerAccountId()).isEqualTo(CAROL.accountId());
	}

	@Test
	void userDeclarationsOverrideOtherSources() {
		OwnershipDeclaration declaration = new OwnershipDeclaration(1L);
		declaration.setResourcePath(RESOURCE);
		declaration.setObjectId("201");
		declaration.setOwnerAccountId(BOB.accountId());
		declaration.setGrants(List.of(new GrantDeclaration(CAROL.accountId(), AccessPermission.FULL)));
		when(declarations.findAllByTargetIdOrderByResourcePathAscObjectIdAsc(1L)).thenReturn(List.of(declaration));

		OwnershipGraph g = analyze(sharingObservations(), null, EnumSet.allOf(OwnershipSource.class));

		assertThat(g.decide(CAROL, object(g, "201"), EndpointAction.DELETE)).isEqualTo(AccessDecision.LEGITIMATE);
		assertThat(object(g, "201").ownerSource()).isEqualTo(OwnershipSource.USER_PROVIDED);
	}

	@Test
	void withoutOwnershipEvidenceAuthorizationIsUnknown() {
		OwnershipGraph g = analyze(sharingObservations(), null, EnumSet.of(OwnershipSource.SPECIFICATION));

		assertThat(object(g, "101").hasKnownOwner()).isFalse();
		assertThat(g.decide(CAROL, object(g, "101"), EndpointAction.READ)).isEqualTo(AccessDecision.UNKNOWN);
	}
}
