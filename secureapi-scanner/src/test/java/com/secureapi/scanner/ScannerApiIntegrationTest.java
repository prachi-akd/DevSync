package com.secureapi.scanner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.secureapi.scanner.common.Json;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:scanner-test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
		"scanner.bootstrap.enabled=false" })
@AutoConfigureMockMvc
class ScannerApiIntegrationTest {

	private static final String PASSWORD = "Research@12345";

	@Autowired
	MockMvc mvc;

	private String owner;
	private String other;

	@BeforeEach
	void users() throws Exception {
		owner = registerAndLogin("owner-" + UUID.randomUUID().toString().substring(0, 8));
		other = registerAndLogin("other-" + UUID.randomUUID().toString().substring(0, 8));
	}

	private String registerAndLogin(String username) throws Exception {
		mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(Json.write(Map.of("username", username, "email", username + "@example.org", "password", PASSWORD))))
				.andExpect(status().isCreated());
		String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(Json.write(Map.of("username", username, "password", PASSWORD))))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.accessToken");
	}

	private static MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
	}

	private Integer createTarget(String token) throws Exception {
		String body = mvc.perform(as(token, post("/api/targets")).content("""
				{"name":"Lab","baseUrl":"http://localhost:8081","authorizationConfirmed":true,
				 "loginPath":"/api/auth/login","identityPath":"/api/users/me","resetPath":"/api/lab/reset",
				 "groundTruthPath":"/api/lab/ground-truth","ownershipMetadataPath":"/api/lab/ownership",
				 "scenarioPath":"/api/lab/scenario"}"""))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.id");
	}

	@Test
	void requiresAuthenticationExceptForHealth() throws Exception {
		mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
		mvc.perform(get("/api/targets")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/targets").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void rejectsTargetsWithoutTestingAuthorization() throws Exception {
		mvc.perform(as(owner, post("/api/targets")).content("""
				{"name":"Lab","baseUrl":"http://localhost:8081","authorizationConfirmed":false}"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void targetsOfOtherResearchersAreInvisible() throws Exception {
		Integer id = createTarget(owner);

		mvc.perform(as(other, get("/api/targets/" + id))).andExpect(status().isNotFound());
		mvc.perform(as(other, put("/api/targets/" + id)).content("""
				{"name":"x","baseUrl":"http://localhost:1","authorizationConfirmed":true}"""))
				.andExpect(status().isNotFound());
		mvc.perform(as(other, delete("/api/targets/" + id))).andExpect(status().isNotFound());
		mvc.perform(as(other, get("/api/targets/" + id + "/accounts"))).andExpect(status().isNotFound());
		mvc.perform(as(other, get("/api/targets/" + id + "/endpoints"))).andExpect(status().isNotFound());
		mvc.perform(as(other, get("/api/scans").param("targetId", id.toString()))).andExpect(status().isNotFound());
		mvc.perform(as(other, get("/api/targets"))).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(as(owner, get("/api/targets/" + id))).andExpect(status().isOk());
	}

	@Test
	void importsSpecificationAndClassifiesEndpoints() throws Exception {
		Integer id = createTarget(owner);
		String spec = new ClassPathResource("target-openapi.json").getContentAsString(StandardCharsets.UTF_8);

		mvc.perform(as(owner, post("/api/targets/" + id + "/spec"))
				.content(Json.write(Map.of("content", spec, "sourceName", "target-openapi.json"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.format").value("OPENAPI_3"));

		String body = mvc.perform(as(owner, get("/api/targets/" + id + "/endpoints")))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		List<Map<String, Object>> endpoints = JsonPath.read(body, "$");

		assertThat(action(endpoints, "GET", "/api/students", "listStudents")).isEqualTo("LIST");
		assertThat(action(endpoints, "GET", "/api/students", "listStudentsByQuery")).isEqualTo("READ");
		assertThat(action(endpoints, "GET", "/api/students/{id}", null)).isEqualTo("READ");
		assertThat(action(endpoints, "PATCH", "/api/students/{id}", null)).isEqualTo("PATCH");
		assertThat(action(endpoints, "POST", "/api/students", null)).isEqualTo("CREATE");
		assertThat(action(endpoints, "POST", "/api/students/lookup", null)).isEqualTo("READ");

		Map<String, Object> get = find(endpoints, "GET", "/api/students/{id}", null);
		assertThat(get.get("ownerField")).isEqualTo("ownerId");
		assertThat(get.get("uuidField")).isEqualTo("publicId");
		assertThat(get.get("hintSource")).isEqualTo("SPEC_EXTENSION");
		assertThat(get.get("scannable")).isEqualTo(true);
		assertThat(find(endpoints, "POST", "/api/students/lookup", null).get("resourcePath")).isEqualTo("/api/students");

		assertThat(endpoints.stream().filter(e -> String.valueOf(e.get("path")).startsWith("/api/lab/")))
				.isNotEmpty().allMatch(e -> Boolean.TRUE.equals(e.get("excluded")));
	}

	@Test
	void accountSecretsAreNeverReturned() throws Exception {
		Integer id = createTarget(owner);
		String body = mvc.perform(as(owner, post("/api/targets/" + id + "/accounts")).content("""
				{"label":"alice","role":"TEST_USER","authType":"CREDENTIALS","username":"alice","password":"Alice@12345"}"""))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

		assertThat(body).doesNotContain("Alice@12345").contains("\"hasPassword\":true");
		String list = mvc.perform(as(owner, get("/api/targets/" + id + "/accounts"))).andReturn().getResponse()
				.getContentAsString();
		assertThat(list).doesNotContain("Alice@12345").doesNotContain("passwordEncrypted");
	}

	@Test
	void scansRequireAConfiguredTarget() throws Exception {
		Integer id = createTarget(owner);
		mvc.perform(as(owner, post("/api/scans")).content("{\"targetId\":" + id + ",\"mode\":\"COMPARATIVE\"}"))
				.andExpect(status().isUnprocessableContent());
		mvc.perform(as(other, post("/api/scans")).content("{\"targetId\":" + id + ",\"mode\":\"COMPARATIVE\"}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void dashboardAndScenarioTemplatesAreAvailable() throws Exception {
		mvc.perform(as(owner, get("/api/dashboard"))).andExpect(status().isOk()).andExpect(jsonPath("$.scans").value(0));
		mvc.perform(as(owner, get("/api/experiments/scenario-templates/secureapi-lab")))
				.andExpect(status().isOk()).andExpect(jsonPath("$[0].payload.preset").value("SECURE"));
	}

	private static String action(List<Map<String, Object>> endpoints, String method, String path, String operationId) {
		return String.valueOf(find(endpoints, method, path, operationId).get("action"));
	}

	private static Map<String, Object> find(List<Map<String, Object>> endpoints, String method, String path,
			String operationId) {
		return endpoints.stream()
				.filter(e -> method.equals(e.get("method")) && path.equals(e.get("path")))
				.filter(e -> operationId == null || operationId.equals(e.get("operationId")))
				.findFirst().orElseThrow(() -> new AssertionError(method + " " + path + " not found"));
	}
}
