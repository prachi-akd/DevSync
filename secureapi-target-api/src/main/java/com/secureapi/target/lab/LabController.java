package com.secureapi.target.lab;

import com.secureapi.target.authorization.Scenario;
import com.secureapi.target.authorization.ScenarioPreset;
import com.secureapi.target.authorization.ScenarioRegistry;
import com.secureapi.target.lab.dto.GroundTruthReport;
import com.secureapi.target.lab.dto.OwnershipMetadataResponse;
import com.secureapi.target.lab.dto.ResetResponse;
import com.secureapi.target.lab.dto.ResetSummary;
import com.secureapi.target.lab.dto.ScenarioResponse;
import com.secureapi.target.lab.dto.ScenarioUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Experiment control plane. Restricted to ADMIN; scanners should exclude the "Lab" tag from testing. */
@RestController
@RequestMapping("/api/lab")
@Tag(name = "Lab", description = "Admin-only experiment control: reset, scenarios, ownership metadata, ground truth")
public class LabController {

	private final LabDataService labData;
	private final ScenarioRegistry scenarios;
	private final GroundTruthService groundTruth;
	private final OwnershipMetadataService ownership;

	public LabController(LabDataService labData, ScenarioRegistry scenarios, GroundTruthService groundTruth,
			OwnershipMetadataService ownership) {
		this.labData = labData;
		this.scenarios = scenarios;
		this.groundTruth = groundTruth;
		this.ownership = ownership;
	}

	@PostMapping("/reset")
	@Operation(operationId = "labReset", summary = "Restore the fixed experimental dataset (optionally also the configured default scenario)")
	public ResetResponse reset(@RequestParam(defaultValue = "false") boolean restoreDefaultScenario) {
		ResetSummary summary = labData.reset();
		Scenario scenario = restoreDefaultScenario ? scenarios.restoreDefault() : scenarios.current();
		return new ResetResponse(summary, ScenarioResponse.from(scenario));
	}

	@GetMapping("/scenario")
	@Operation(operationId = "labGetScenario", summary = "Active authorization scenario")
	public ScenarioResponse currentScenario() {
		return ScenarioResponse.from(scenarios.current());
	}

	@PutMapping("/scenario")
	@Operation(operationId = "labUpdateScenario", summary = "Switch the active authorization scenario at runtime")
	public ScenarioResponse updateScenario(@Valid @RequestBody ScenarioUpdateRequest request) {
		Scenario scenario = Scenario.of(request.preset(), request.denialStyleOrDefault(), request.overridesOrEmpty());
		return ScenarioResponse.from(scenarios.apply(scenario));
	}

	@GetMapping("/scenario/presets")
	@Operation(operationId = "labListPresets", summary = "Available scenario presets")
	public List<ScenarioResponse> presets() {
		return Arrays.stream(ScenarioPreset.values())
				.map(p -> ScenarioResponse.from(Scenario.of(p, scenarios.current().denialStyle(), Map.of())))
				.toList();
	}

	@GetMapping("/ownership")
	@Operation(operationId = "labOwnership", summary = "Ownership and sharing metadata for every resource")
	public OwnershipMetadataResponse ownership() {
		return ownership.describe();
	}

	@GetMapping("/ground-truth")
	@Operation(operationId = "labGroundTruth", summary = "Expected BOLA findings for the active scenario and current data")
	public GroundTruthReport groundTruth() {
		return groundTruth.build();
	}
}
