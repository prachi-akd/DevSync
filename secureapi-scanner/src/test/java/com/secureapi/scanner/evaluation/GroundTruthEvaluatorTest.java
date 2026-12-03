package com.secureapi.scanner.evaluation;

import static org.assertj.core.api.Assertions.assertThat;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.finding.Finding;
import com.secureapi.scanner.finding.GroundTruthClassification;
import com.secureapi.scanner.scan.ScanApproach;
import com.secureapi.scanner.spec.EndpointAction;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GroundTruthEvaluatorTest {

	private static final String GROUND_TRUTH = """
			{"scenario":{"preset":"MIXED","denialStyle":"FORBIDDEN"},
			 "objectAccess":[
			  {"username":"alice","studentId":201,"action":"READ","vulnerable":true},
			  {"username":"alice","studentId":102,"action":"READ","vulnerable":false},
			  {"username":"alice","studentId":201,"action":"DELETE","vulnerable":false},
			  {"username":"bob","studentId":101,"action":"READ","vulnerable":true},
			  {"username":"admin","studentId":101,"action":"READ","vulnerable":false}],
			 "listExposure":[{"username":"alice","vulnerable":true},{"username":"bob","vulnerable":false}],
			 "ownerAssignment":[{"username":"alice","vulnerable":false}]}""";

	private final GroundTruthEvaluator evaluator = new GroundTruthEvaluator();

	private static Finding finding(String user, String objectId, EndpointAction action) {
		Finding f = new Finding(1L, 1L, 1L, ScanApproach.OWNERSHIP_AWARE);
		f.setEndpoint(1L, "GET", "/api/students/{id}", action);
		f.setTarget("/api/students", objectId, "path id", objectId);
		f.setAccounts(user, user, null);
		return f;
	}

	private static Efficiency efficiency() {
		return new Efficiency(10, 2, 8, 3, 8, 1, 12, 4, 100, null);
	}

	@Test
	void countsEachKeyOnceAndTreatsUnknownKeysAsFalsePositives() {
		GroundTruth gt = GroundTruth.parse(Json.read(GROUND_TRUTH), Set.of("alice", "bob"),
				EnumSet.of(EndpointAction.READ, EndpointAction.DELETE, EndpointAction.LIST));
		List<Finding> findings = List.of(
				finding("alice", "201", EndpointAction.READ),
				finding("alice", "201", EndpointAction.READ),
				finding("alice", "102", EndpointAction.READ),
				finding("alice", "999", EndpointAction.READ));

		EvaluationResult result = evaluator.evaluate(gt, findings, efficiency());

		assertThat(result.scenario()).isEqualTo("MIXED / FORBIDDEN");
		assertThat(result.universeSize()).isEqualTo(6);
		assertThat(result.groundTruthVulnerable()).isEqualTo(3);
		ConfusionMatrix m = result.overall();
		assertThat(m.truePositives()).isEqualTo(1);
		assertThat(m.falsePositives()).isEqualTo(2);
		assertThat(m.falseNegatives()).isEqualTo(2);
		assertThat(m.trueNegatives()).isEqualTo(2);
		assertThat(m.precision()).isEqualTo(0.3333);
		assertThat(m.recall()).isEqualTo(0.3333);
		assertThat(result.falseNegativeKeys()).containsExactlyInAnyOrder("bob READ 101", "alice LIST *");
		assertThat(result.perAction()).containsKeys("READ", "DELETE", "LIST").doesNotContainKey("CREATE");
		assertThat(result.efficiency().requestsPerTruePositive()).isEqualTo(12.0);
	}

	@Test
	void classifiesFindings() {
		GroundTruth gt = GroundTruth.parse(Json.read(GROUND_TRUTH), Set.of("alice", "bob"),
				EnumSet.of(EndpointAction.READ, EndpointAction.LIST));
		assertThat(evaluator.classify(gt, finding("alice", "201", EndpointAction.READ)))
				.isEqualTo(GroundTruthClassification.TRUE_POSITIVE);
		assertThat(evaluator.classify(gt, finding("alice", "102", EndpointAction.READ)))
				.isEqualTo(GroundTruthClassification.FALSE_POSITIVE);
		assertThat(evaluator.classify(gt, finding("alice", null, EndpointAction.LIST)))
				.isEqualTo(GroundTruthClassification.TRUE_POSITIVE);
	}

	@Test
	void ratiosAreUndefinedWithoutPositives() {
		ConfusionMatrix secure = ConfusionMatrix.of(0, 0, 0, 10);
		assertThat(secure.precision()).isNull();
		assertThat(secure.recall()).isNull();
		assertThat(secure.f1()).isNull();
		assertThat(secure.falsePositiveRate()).isEqualTo(0.0);

		ConfusionMatrix allWrong = ConfusionMatrix.of(0, 5, 0, 5);
		assertThat(allWrong.precision()).isEqualTo(0.0);
		assertThat(allWrong.f1()).isEqualTo(0.0);
		assertThat(allWrong.falsePositiveRate()).isEqualTo(0.5);

		assertThat(ConfusionMatrix.of(3, 1, 1, 5).f1()).isEqualTo(0.75);
	}
}
