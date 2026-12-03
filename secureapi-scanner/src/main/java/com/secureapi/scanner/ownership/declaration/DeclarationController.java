package com.secureapi.scanner.ownership.declaration;

import com.secureapi.scanner.auth.CurrentUser;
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
@RequestMapping("/api/targets/{targetId}/ownership/declarations")
@Tag(name = "Ownership", description = "User-provided ownership metadata")
public class DeclarationController {

	private final DeclarationService service;

	public DeclarationController(DeclarationService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "List ownership declarations")
	public List<DeclarationResponse> list(CurrentUser user, @PathVariable Long targetId) {
		return service.list(user, targetId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Declare the owner and grants of an object")
	public DeclarationResponse create(CurrentUser user, @PathVariable Long targetId,
			@Valid @RequestBody DeclarationRequest request) {
		return service.create(user, targetId, request);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Update a declaration")
	public DeclarationResponse update(CurrentUser user, @PathVariable Long targetId, @PathVariable Long id,
			@Valid @RequestBody DeclarationRequest request) {
		return service.update(user, targetId, id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Delete a declaration")
	public void delete(CurrentUser user, @PathVariable Long targetId, @PathVariable Long id) {
		service.delete(user, targetId, id);
	}
}
