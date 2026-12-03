package com.secureapi.scanner.auth;

import com.secureapi.scanner.auth.dto.LoginRequest;
import com.secureapi.scanner.auth.dto.RegisterRequest;
import com.secureapi.scanner.auth.dto.TokenResponse;
import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.user.Role;
import com.secureapi.scanner.user.ScannerUser;
import com.secureapi.scanner.user.ScannerUserRepository;
import com.secureapi.scanner.user.UserResponse;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private static final String INVALID_CREDENTIALS = "Invalid username or password";

	private final ScannerUserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final TokenService tokens;
	private final String timingDummyHash;

	public AuthService(ScannerUserRepository users, PasswordEncoder passwordEncoder, TokenService tokens) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.tokens = tokens;
		this.timingDummyHash = passwordEncoder.encode("timing-equalisation-dummy");
	}

	@Transactional(readOnly = true)
	public TokenResponse login(LoginRequest request) {
		Optional<ScannerUser> user = users.findByUsername(request.username());
		boolean matches = passwordEncoder.matches(request.password(),
				user.map(ScannerUser::getPasswordHash).orElse(timingDummyHash));
		if (user.isEmpty() || !matches) {
			throw ApiException.unauthorized(INVALID_CREDENTIALS);
		}
		return issue(user.get());
	}

	@Transactional
	public TokenResponse register(RegisterRequest request) {
		if (users.existsByUsername(request.username()) || users.existsByEmail(request.email())) {
			throw ApiException.conflict("Username or email is already registered");
		}
		ScannerUser user = users.save(new ScannerUser(request.username(), request.email(),
				passwordEncoder.encode(request.password()), Role.RESEARCHER));
		return issue(user);
	}

	private TokenResponse issue(ScannerUser user) {
		TokenService.IssuedToken token = tokens.issue(user);
		return new TokenResponse(token.value(), "Bearer", token.expiresInSeconds(), UserResponse.from(user));
	}
}
