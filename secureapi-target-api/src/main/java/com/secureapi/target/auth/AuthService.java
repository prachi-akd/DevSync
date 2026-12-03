package com.secureapi.target.auth;

import com.secureapi.target.auth.dto.LoginRequest;
import com.secureapi.target.auth.dto.TokenResponse;
import com.secureapi.target.common.AuthenticationFailedException;
import com.secureapi.target.user.AppUser;
import com.secureapi.target.user.UserRepository;
import com.secureapi.target.user.dto.UserResponse;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private static final String INVALID_CREDENTIALS = "Invalid username or password";

	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final TokenService tokens;
	private final String timingDummyHash;

	public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.tokens = tokens;
		this.timingDummyHash = passwordEncoder.encode("timing-equalisation-dummy");
	}

	@Transactional(readOnly = true)
	public TokenResponse login(LoginRequest request) {
		Optional<AppUser> user = users.findByUsername(request.username());
		// Hash even for unknown users so response time does not reveal which usernames exist.
		String hash = user.map(AppUser::getPasswordHash).orElse(timingDummyHash);
		boolean matches = passwordEncoder.matches(request.password(), hash);
		if (user.isEmpty() || !matches) {
			throw new AuthenticationFailedException(INVALID_CREDENTIALS);
		}
		TokenService.IssuedToken token = tokens.issue(user.get());
		return new TokenResponse(token.value(), "Bearer", token.expiresInSeconds(), UserResponse.from(user.get()));
	}
}
