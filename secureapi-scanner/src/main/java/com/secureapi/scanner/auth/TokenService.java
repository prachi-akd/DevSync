package com.secureapi.scanner.auth;

import com.secureapi.scanner.config.ScannerProperties;
import com.secureapi.scanner.user.ScannerUser;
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
	private final ScannerProperties.Jwt settings;

	public TokenService(JwtEncoder encoder, ScannerProperties properties) {
		this.encoder = encoder;
		this.settings = properties.jwt();
	}

	public IssuedToken issue(ScannerUser user) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(settings.issuer())
				.subject(String.valueOf(user.getId()))
				.issuedAt(now)
				.expiresAt(now.plus(settings.ttl()))
				.claim("username", user.getUsername())
				.claim("roles", List.of(user.getRole().name()))
				.build();
		String value = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
		return new IssuedToken(value, settings.ttl().toSeconds());
	}

	public record IssuedToken(String value, long expiresInSeconds) {
	}
}
