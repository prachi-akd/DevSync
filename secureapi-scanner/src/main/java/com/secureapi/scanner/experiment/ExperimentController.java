package com.secureapi.scanner.experiment;

import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.experiment.dto.ExperimentRequest;
import com.secureapi.scanner.experiment.dto.ExperimentResponse;
import com.secureapi.scanner.experiment.dto.ExperimentScenario;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/experiments")
@Tag(name = "Experiments", description = "Baseline vs. ownership-aware evaluation across target scenarios")
public class ExperimentController {

	private final ExperimentService service;

	public ExperimentController(ExperimentService service) {
		this.service = service;
	}

	@GetMapping("/scenario-templates/secureapi-lab")
	@Operation(summary = "Scenario set for the bundled SecureAPI target API")
	public List<ExperimentScenario> labTemplate() {
		return LabScenarioCatalog.secureApiLab();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.ACCEPTED)
	@Operation(summary = "Queue an experiment (one comparative scan per scenario)")
	public ExperimentResponse create(CurrentUser user, @Valid @RequestBody ExperimentRequest request) {
		return service.create(user, request);
	}

	@GetMapping
	@Operation(summary = "List experiments")
	public List<ExperimentResponse> list(CurrentUser user) {
		return service.list(user);
	}

	@GetMapping("/{experimentId}")
	@Operation(summary = "Experiment progress and aggregated results")
	public ExperimentResponse get(CurrentUser user, @PathVariable Long experimentId) {
		return service.get(user, experimentId);
	}

	@PostMapping("/{experimentId}/cancel")
	@Operation(summary = "Cancel a running experiment")
	public ExperimentResponse cancel(CurrentUser user, @PathVariable Long experimentId) {
		return service.cancel(user, experimentId);
	}

	@DeleteMapping("/{experimentId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Delete an experiment and its scans")
	public void delete(CurrentUser user, @PathVariable Long experimentId) {
		service.delete(user, experimentId);
	}
}
