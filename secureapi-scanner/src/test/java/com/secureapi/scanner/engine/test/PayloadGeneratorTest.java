package com.secureapi.scanner.engine.test;

import static org.assertj.core.api.Assertions.assertThat;

import com.secureapi.scanner.common.Json;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class PayloadGeneratorTest {

	private static final JsonNode SCHEMA = Json.read("""
			{"type":"object","properties":{
			  "id":{"type":"integer","readOnly":true},
			  "fullName":{"type":"string","maxLength":120,"pattern":".*\\\\S.*"},
			  "email":{"type":"string","format":"email"},
			  "status":{"type":"string","enum":["ACTIVE","INACTIVE"]},
			  "enrollmentYear":{"type":"integer","minimum":1990,"maximum":2100},
			  "gpa":{"type":"number","minimum":0,"maximum":10},
			  "ownerId":{"type":"integer"}}}""");

	private final PayloadGenerator generator = new PayloadGenerator();

	@Test
	void fullBodyRespectsSchemaConstraintsAndCarriesCanary() {
		PayloadGenerator.Payload p = generator.full(SCHEMA, null, Set.of("ownerId"));

		assertThat(p.canaryField()).isEqualTo("fullName");
		assertThat(p.canaryValue()).startsWith(PayloadGenerator.CANARY_PREFIX);
		assertThat(p.body().get("fullName").asString()).isEqualTo(p.canaryValue());
		assertThat(p.body().get("email").asString()).contains("@");
		assertThat(p.body().get("status").asString()).isEqualTo("ACTIVE");
		assertThat(p.body().get("enrollmentYear").asInt()).isBetween(1990, 2100);
		assertThat(p.body().get("gpa").asDouble()).isBetween(0.0, 10.0);
		assertThat(p.body().has("id")).isFalse();
		assertThat(p.body().has("ownerId")).isFalse();
	}

	@Test
	void fullBodyReusesTheOwnersView() {
		JsonNode ownerView = Json.read("{\"id\":201,\"fullName\":\"Bob S\",\"email\":\"bob.s@uni.edu\",\"gpa\":7.5}");
		PayloadGenerator.Payload p = generator.full(SCHEMA, ownerView, Set.of());

		assertThat(p.body().get("email").asString()).isEqualTo("bob.s@uni.edu");
		assertThat(p.body().get("gpa").asDouble()).isEqualTo(7.5);
		assertThat(p.body().get("fullName").asString()).isEqualTo(p.canaryValue());
	}

	@Test
	void minimalBodyOnlyChangesTheCanaryField() {
		PayloadGenerator.Payload p = generator.minimal(SCHEMA, Set.of());

		assertThat(p.body().propertyNames()).containsExactly("fullName");
		assertThat(p.canaryValue()).isNotEqualTo(generator.minimal(SCHEMA, Set.of()).canaryValue());
	}

	@Test
	void noCanaryWhenThePatternRejectsIt() {
		JsonNode digitsOnly = Json.read("{\"properties\":{\"code\":{\"type\":\"string\",\"pattern\":\"^[0-9]+$\"}}}");
		assertThat(PayloadGenerator.canaryField(digitsOnly, Set.of())).isNull();
	}
}
