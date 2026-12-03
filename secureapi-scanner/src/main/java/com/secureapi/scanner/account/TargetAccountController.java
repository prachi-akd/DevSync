package com.secureapi.scanner.account;

import com.secureapi.scanner.account.dto.AccountRequest;
import com.secureapi.scanner.account.dto.AccountResponse;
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
@RequestMapping("/api/targets/{targetId}/accounts")
@Tag(name = "Target accounts", description = "Test accounts used to authenticate against a target")
public class TargetAccountController {

	private final TargetAccountService service;

	public TargetAccountController(TargetAccountService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "List accounts (secrets are never returned)")
	public List<AccountResponse> list(CurrentUser user, @PathVariable Long targetId) {
		return service.list(user, targetId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Add a test or control account")
	public AccountResponse create(CurrentUser user, @PathVariable Long targetId,
			@Valid @RequestBody AccountRequest request) {
		return service.create(user, targetId, request);
	}

	@PutMapping("/{accountId}")
	@Operation(summary = "Update an account")
	public AccountResponse update(CurrentUser user, @PathVariable Long targetId, @PathVariable Long accountId,
			@Valid @RequestBody AccountRequest request) {
		return service.update(user, targetId, accountId, request);
	}

	@DeleteMapping("/{accountId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Delete an account")
	public void delete(CurrentUser user, @PathVariable Long targetId, @PathVariable Long accountId) {
		service.delete(user, targetId, accountId);
	}

	@PostMapping("/{accountId}/verify")
	@Operation(summary = "Log in and resolve the account's identity on the target")
	public AccountResponse verify(CurrentUser user, @PathVariable Long targetId, @PathVariable Long accountId) {
		return service.verify(user, targetId, accountId);
	}
}
