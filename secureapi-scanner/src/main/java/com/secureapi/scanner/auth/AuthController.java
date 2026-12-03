package com.secureapi.scanner.auth;

import com.secureapi.scanner.auth.dto.LoginRequest;
import com.secureapi.scanner.auth.dto.RegisterRequest;
import com.secureapi.scanner.auth.dto.TokenResponse;
import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.user.ScannerUserRepository;
import com.secureapi.scanner.user.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class AuthController {

	private final AuthService authService;
	private final ScannerUserRepository users;

	public AuthController(AuthService authService, ScannerUserRepository users) {
		this.authService = authService;
		this.users = users;
	}

	@PostMapping("/login")
	@SecurityRequirements
	@Operation(summary = "Sign in to the scanner")
	public TokenResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	@SecurityRequirements
	@Operation(summary = "Create a researcher account")
	public TokenResponse register(@Valid @RequestBody RegisterRequest request) {
		return authService.register(request);
	}

	@GetMapping("/me")
	@Transactional(readOnly = true)
	@Operation(summary = "Current scanner user")
	public UserResponse me(CurrentUser user) {
		return users.findById(user.id()).map(UserResponse::from)
				.orElseThrow(() -> ApiException.unauthorized("Session user no longer exists"));
	}
}
