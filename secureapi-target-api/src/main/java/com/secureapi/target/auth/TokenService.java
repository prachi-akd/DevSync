package com.secureapi.target.auth;

import com.secureapi.target.config.TargetProperties;
import com.secureapi.target.user.AppUser;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

	private final JwtEncoder encoder;
	private final TargetProperties.Jwt settings;

	public TokenService(JwtEncoder encoder, TargetProperties properties) {
		this.encoder = encoder;
		this.settings = properties.jwt();
	}

	public IssuedToken issue(AppUser user) {
		Instant now = Instant.now();
		Instant expiresAt = now.plus(settings.ttl());
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(settings.issuer())
				.subject(String.valueOf(user.getId()))
				.issuedAt(now)
				.expiresAt(expiresAt)
				.claim("username", user.getUsername())
				.claim("roles", List.of(user.getRole().name()))
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new IssuedToken(value, settings.ttl().toSeconds());
	}

	public record IssuedToken(String value, long expiresInSeconds) {
	}
}
