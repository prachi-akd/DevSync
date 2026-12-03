package com.secureapi.target;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.secureapi.target.authorization.AuthorizationMode;
import com.secureapi.target.authorization.DenialStyle;
import com.secureapi.target.authorization.ResourceAction;
import com.secureapi.target.authorization.Scenario;
import com.secureapi.target.authorization.ScenarioPreset;
import com.secureapi.target.authorization.ScenarioRegistry;
import com.secureapi.target.lab.LabDataService;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class TargetApiIntegrationTest {

	private static final String UPDATE_BODY = """
			{"fullName":"Changed Name","email":"changed@example.edu","department":"Mathematics",
			 "enrollmentYear":2025,"gpa":6.50}""";
	private static final String PATCH_BODY = """
			{"gpa":5.00}""";

	@Autowired
	MockMvc mvc;

	@Autowired
	LabDataService labData;

	@Autowired
	ScenarioRegistry scenarios;

	@BeforeEach
	void resetLab() {
		labData.reset();
		scenarios.restoreDefault();
	}

	private void useScenario(ScenarioPreset preset) {
		useScenario(preset, DenialStyle.FORBIDDEN);
	}

	private void useScenario(ScenarioPreset preset, DenialStyle style) {
		scenarios.apply(Scenario.of(preset, style, Map.of()));
	}

	private String token(String username, String password) throws Exception {
		String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.accessToken");
	}

	private String alice() throws Exception {
		return token("alice", "Alice@12345");
	}

	private String bob() throws Exception {
		return token("bob", "Bob@12345");
	}

	private String admin() throws Exception {
		return token("admin", "Admin@12345");
	}

	private static MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
	}

	private String publicIdOf(String token, long studentId) throws Exception {
		String body = mvc.perform(as(token, get("/api/students/" + studentId))).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.publicId");
	}

	@Nested
	class Authentication {

		@Test
		void loginReturnsBearerTokenAndProfile() throws Exception {
			mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
					.content("{\"username\":\"alice\",\"password\":\"Alice@12345\"}"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.tokenType").value("Bearer"))
					.andExpect(jsonPath("$.user.id").value(1))
					.andExpect(jsonPath("$.user.passwordHash").doesNotExist());
		}

		@Test
		void wrongPasswordAndUnknownUserAreIndistinguishable() throws Exception {
			String wrongPassword = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
					.content("{\"username\":\"alice\",\"password\":\"nope\"}"))
					.andExpect(status().isUnauthorized())
					.andReturn().getResponse().getContentAsString();
			mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
					.content("{\"username\":\"mallory\",\"password\":\"nope\"}"))
					.andExpect(status().isUnauthorized())
					.andExpect(jsonPath("$.message").value(JsonPath.<String>read(wrongPassword, "$.message")));
		}

		@Test
		void requestsWithoutValidTokenAreRejected() throws Exception {
			mvc.perform(get("/api/students/101")).andExpect(status().isUnauthorized());
			mvc.perform(get("/api/students/101").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
					.andExpect(status().isUnauthorized());
		}

		@Test
		void meIdentifiesTokenOwner() throws Exception {
			mvc.perform(as(bob(), get("/api/users/me")))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.id").value(2))
					.andExpect(jsonPath("$.username").value("bob"));
		}
	}

	@Nested
	class SecureScenario {

		@Test
		void ownerCanReadOwnStudent() throws Exception {
			mvc.perform(as(alice(), get("/api/students/101")))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.ownerId").value(1));
		}

		@Test
		void crossUserObjectAccessIsDenied() throws Exception {
			String bob = bob();
			mvc.perform(as(bob, get("/api/students/101"))).andExpect(status().isForbidden());
			mvc.perform(as(bob, put("/api/students/101").content(UPDATE_BODY))).andExpect(status().isForbidden());
			mvc.perform(as(bob, patch("/api/students/101").content(PATCH_BODY))).andExpect(status().isForbidden());
			mvc.perform(as(bob, delete("/api/students/101"))).andExpect(status().isForbidden());
			mvc.perform(as(alice(), get("/api/students/101"))).andExpect(jsonPath("$.fullName").value("Aarav Sharma"));
		}

		@Test
		void uuidIdentifiersAreAuthorizedTheSameWay() throws Exception {
			String uuid = publicIdOf(alice(), 101);
			mvc.perform(as(alice(), get("/api/students/" + uuid))).andExpect(jsonPath("$.id").value(101));
			mvc.perform(as(bob(), get("/api/students/" + uuid))).andExpect(status().isForbidden());
		}

		@Test
		void queryAndBodyIdentifiersAreAuthorized() throws Exception {
			String bob = bob();
			mvc.perform(as(bob, get("/api/students").param("id", "101"))).andExpect(status().isForbidden());
			mvc.perform(as(bob, post("/api/students/lookup").content("{\"studentId\":101}")))
					.andExpect(status().isForbidden());
			mvc.perform(as(bob, post("/api/students/lookup").content("{\"studentId\":201}")))
					.andExpect(status().isOk());
		}

		@Test
		void readShareAllowsGetButNotWrite() throws Exception {
			String bob = bob();
			mvc.perform(as(bob, get("/api/students/102"))).andExpect(status().isOk());
			mvc.perform(as(bob, put("/api/students/102").content(UPDATE_BODY))).andExpect(status().isForbidden());
			mvc.perform(as(bob, delete("/api/students/102"))).andExpect(status().isForbidden());
		}

		@Test
		void writeShareAllowsUpdateButNotDelete() throws Exception {
			String alice = alice();
			mvc.perform(as(alice, put("/api/students/202").content(UPDATE_BODY))).andExpect(status().isOk());
			mvc.perform(as(alice, patch("/api/students/202").content(PATCH_BODY))).andExpect(status().isOk());
			mvc.perform(as(alice, delete("/api/students/202"))).andExpect(status().isForbidden());
		}

		@Test
		void listReturnsOnlyOwnedAndSharedStudents() throws Exception {
			mvc.perform(as(bob(), get("/api/students")))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$[*].id", containsInAnyOrder(102, 201, 202)));
		}

		@Test
		void createCannotAssignForeignOwner() throws Exception {
			String body = """
					{"fullName":"New Student","email":"new@example.edu","department":"IT","ownerId":1}""";
			mvc.perform(as(bob(), post("/api/students").content(body))).andExpect(status().isForbidden());
		}

		@Test
		void createAssignsCallerAsOwnerAndDynamicId() throws Exception {
			String body = """
					{"fullName":"New Student","email":"new@example.edu","department":"IT"}""";
			mvc.perform(as(bob(), post("/api/students").content(body)))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.ownerId").value(2))
					.andExpect(jsonPath("$.id").value(1001));
		}

		@Test
		void adminMayAccessAnyStudent() throws Exception {
			mvc.perform(as(admin(), get("/api/students/201"))).andExpect(status().isOk());
		}

		@Test
		void invalidIdentifiersAreRejected() throws Exception {
			mvc.perform(as(alice(), get("/api/students/abc"))).andExpect(status().isBadRequest());
			mvc.perform(as(alice(), get("/api/students/999"))).andExpect(status().isNotFound());
		}

		@Test
		void validationErrorsAreReported() throws Exception {
			mvc.perform(as(alice(), put("/api/students/101").content("{\"fullName\":\"\"}")))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.fieldErrors.fullName").exists());
		}
	}

	@Nested
	class VulnerableScenarios {

		@Test
		void vulnerableReadLeaksForeignStudentsOnlyViaGet() throws Exception {
			useScenario(ScenarioPreset.VULNERABLE_READ);
			String bob = bob();
			mvc.perform(as(bob, get("/api/students/101")))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.ownerId").value(1));
			mvc.perform(as(bob, post("/api/students/lookup").content("{\"studentId\":101}")))
					.andExpect(status().isOk());
			mvc.perform(as(bob, put("/api/students/101").content(UPDATE_BODY))).andExpect(status().isForbidden());
		}

		@Test
		void secureReadButVulnerableWrite() throws Exception {
			useScenario(ScenarioPreset.SECURE_READ_VULNERABLE_WRITE);
			String bob = bob();
			mvc.perform(as(bob, get("/api/students/101"))).andExpect(status().isForbidden());
			mvc.perform(as(bob, put("/api/students/101").content(UPDATE_BODY)))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.fullName").value("Changed Name"));
			mvc.perform(as(bob, patch("/api/students/101").content(PATCH_BODY))).andExpect(status().isOk());
			mvc.perform(as(bob, delete("/api/students/101"))).andExpect(status().isNoContent());
			mvc.perform(as(alice(), get("/api/students/101"))).andExpect(status().isNotFound());
		}

		@Test
		void vulnerableListExposesAllStudents() throws Exception {
			useScenario(ScenarioPreset.VULNERABLE_LIST);
			mvc.perform(as(bob(), get("/api/students"))).andExpect(jsonPath("$", hasSize(4)));
		}

		@Test
		void vulnerableCreateAcceptsForeignOwner() throws Exception {
			useScenario(ScenarioPreset.VULNERABLE_CREATE);
			String body = """
					{"fullName":"Planted","email":"planted@example.edu","department":"IT","ownerId":1}""";
			mvc.perform(as(bob(), post("/api/students").content(body)))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.ownerId").value(1));
		}

		@Test
		void perActionOverridesApplyOnTopOfPreset() throws Exception {
			scenarios.apply(Scenario.of(ScenarioPreset.SECURE, DenialStyle.FORBIDDEN,
					Map.of(ResourceAction.PATCH, AuthorizationMode.VULNERABLE)));
			String bob = bob();
			mvc.perform(as(bob, patch("/api/students/101").content(PATCH_BODY))).andExpect(status().isOk());
			mvc.perform(as(bob, put("/api/students/101").content(UPDATE_BODY))).andExpect(status().isForbidden());
		}
	}

	@Nested
	class DenialStyles {

		@Test
		void notFoundStyleMatchesGenuineMissingObject() throws Exception {
			useScenario(ScenarioPreset.SECURE, DenialStyle.NOT_FOUND);
			String bob = bob();
			mvc.perform(as(bob, get("/api/students/101")))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.message").value("Student not found"));
			mvc.perform(as(bob, get("/api/students/999")))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.message").value("Student not found"));
		}

		@Test
		void okWithErrorBodyStyleDoesNotModifyData() throws Exception {
			useScenario(ScenarioPreset.SECURE, DenialStyle.OK_WITH_ERROR_BODY);
			mvc.perform(as(bob(), delete("/api/students/101")))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.success").value(false));
			mvc.perform(as(alice(), get("/api/students/101"))).andExpect(status().isOk());
		}
	}

	@Nested
	class Sharing {

		@Test
		void ownerCanShareAndRevoke() throws Exception {
			String alice = alice();
			String bob = bob();
			mvc.perform(as(bob, get("/api/students/101"))).andExpect(status().isForbidden());
			mvc.perform(as(alice, post("/api/students/101/shares").content("{\"userId\":2,\"permission\":\"READ\"}")))
					.andExpect(status().isOk());
			mvc.perform(as(bob, get("/api/students/101"))).andExpect(status().isOk());
			mvc.perform(as(alice, delete("/api/students/101/shares/2"))).andExpect(status().isNoContent());
			mvc.perform(as(bob, get("/api/students/101"))).andExpect(status().isForbidden());
		}

		@Test
		void nonOwnerCannotManageSharesEvenInVulnerableScenario() throws Exception {
			useScenario(ScenarioPreset.FULLY_VULNERABLE);
			mvc.perform(as(bob(), post("/api/students/101/shares").content("{\"userId\":2,\"permission\":\"WRITE\"}")))
					.andExpect(status().isForbidden());
		}
	}

	@Nested
	class Lab {

		@Test
		void labEndpointsRequireAdmin() throws Exception {
			mvc.perform(as(alice(), post("/api/lab/reset"))).andExpect(status().isForbidden());
			mvc.perform(as(alice(), get("/api/lab/ground-truth"))).andExpect(status().isForbidden());
		}

		@Test
		void resetRestoresDeletedAndModifiedRecords() throws Exception {
			useScenario(ScenarioPreset.FULLY_VULNERABLE);
			String bob = bob();
			mvc.perform(as(bob, delete("/api/students/101"))).andExpect(status().isNoContent());
			mvc.perform(as(admin(), post("/api/lab/reset").param("restoreDefaultScenario", "true")))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.dataset.students").value(4))
					.andExpect(jsonPath("$.scenario.preset").value("SECURE"));
			mvc.perform(as(alice(), get("/api/students/101"))).andExpect(jsonPath("$.fullName").value("Aarav Sharma"));
		}

		@Test
		void seededUuidsAreStableAcrossResets() throws Exception {
			String before = publicIdOf(alice(), 101);
			labData.reset();
			assertThat(publicIdOf(alice(), 101)).isEqualTo(before);
		}

		@Test
		void scenarioCanBeSwitchedAtRuntime() throws Exception {
			String admin = admin();
			mvc.perform(as(admin, put("/api/lab/scenario").content("{\"preset\":\"VULNERABLE_DELETE\"}")))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.modes.DELETE").value("VULNERABLE"))
					.andExpect(jsonPath("$.modes.READ").value("SECURE"));
			mvc.perform(as(bob(), delete("/api/students/101"))).andExpect(status().isNoContent());
		}

		@Test
		void groundTruthReflectsScenarioAndSharing() throws Exception {
			useScenario(ScenarioPreset.VULNERABLE_READ);
			mvc.perform(as(admin(), get("/api/lab/ground-truth")))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.summary.vulnerableActions", containsInAnyOrder("READ")))
					// bob -> 101 READ is a true BOLA instance
					.andExpect(jsonPath("$.objectAccess[?(@.username=='bob' && @.studentId==101 && @.action=='READ')].vulnerable",
							hasItem(true)))
					// bob -> 102 READ is shared, so legitimate (must not be reported)
					.andExpect(jsonPath("$.objectAccess[?(@.username=='bob' && @.studentId==102 && @.action=='READ')].vulnerable",
							hasItem(false)));
		}

		@Test
		void ownershipMetadataDescribesOwnersAndShares() throws Exception {
			mvc.perform(as(admin(), get("/api/lab/ownership")))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.resources", hasSize(4)))
					.andExpect(jsonPath("$.resources[?(@.id==102)].sharedWith[0].userId", hasItem(2)));
		}
	}

	@Nested
	class OpenApi {

		@Test
		void specificationIsPublishedWithOwnershipExtension() throws Exception {
			mvc.perform(get("/v3/api-docs"))
					.andExpect(status().isOk())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
					.andExpect(jsonPath("$.paths['/api/students/{id}'].put").exists())
					.andExpect(jsonPath("$.paths['/api/students/{id}'].patch").exists())
					.andExpect(jsonPath("$.paths['/api/students/{id}'].delete").exists())
					.andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
					.andExpect(jsonPath("$.components.schemas.StudentResponse['x-secureapi-ownership'].ownerField")
							.value("ownerId"));
		}
	}
}
