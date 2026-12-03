package com.secureapi.scanner.target;

import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.target.dto.TargetRequest;
import com.secureapi.scanner.target.dto.TargetResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/targets")
@Tag(name = "Targets", description = "APIs under test")
public class TargetController {

	private final TargetService service;

	public TargetController(TargetService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "List targets")
	public List<TargetResponse> list(CurrentUser user) {
		return service.list(user);
	}

	@GetMapping("/{targetId}")
	@Operation(summary = "Get a target")
	public TargetResponse get(CurrentUser user, @PathVariable Long targetId) {
		return service.get(user, targetId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Register a target API")
	public TargetResponse create(CurrentUser user, @Valid @RequestBody TargetRequest request) {
		return service.create(user, request);
	}

	@PutMapping("/{targetId}")
	@Operation(summary = "Update a target")
	public TargetResponse update(CurrentUser user, @PathVariable Long targetId,
			@Valid @RequestBody TargetRequest request) {
		return service.update(user, targetId, request);
	}

	@DeleteMapping("/{targetId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Delete a target and all of its data")
	public void delete(CurrentUser user, @PathVariable Long targetId) {
		service.delete(user, targetId);
	}
}
