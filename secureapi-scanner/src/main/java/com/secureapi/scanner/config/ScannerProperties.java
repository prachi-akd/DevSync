package com.secureapi.scanner.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "scanner")
public record ScannerProperties(
		@DefaultValue Jwt jwt,
		@DefaultValue Crypto crypto,
		@DefaultValue Http http,
		@DefaultValue Engine engine,
		@DefaultValue Bootstrap bootstrap) {

	public record Jwt(
			@DefaultValue("secureapi-scanner") String issuer,
			String secret,
			@DefaultValue("8h") Duration ttl) {
	}

	/** Key for encrypting stored target credentials at rest. */
	public record Crypto(String secret) {
	}

	/**
	 * @param allowPrivateNetworks whether targets may be on loopback/private addresses (needed for
	 * the local lab; disable on shared deployments). Link-local addresses such as the cloud metadata
	 * service are always refused.
	 */
	public record Http(
			@DefaultValue("8s") Duration connectTimeout,
			@DefaultValue("15s") Duration requestTimeout,
			@DefaultValue("false") boolean followRedirects,
			@DefaultValue("true") boolean allowPrivateNetworks) {
	}

	public record Engine(
			@DefaultValue("500") int maxRequestsPerScan,
			@DefaultValue("40") int maxObjectsPerAccount) {
	}

	/** Optional first admin account created on startup when the user table is empty. */
	public record Bootstrap(
			@DefaultValue("true") boolean enabled,
			@DefaultValue("admin") String username,
			@DefaultValue("admin@secureapi.local") String email,
			String password) {
	}
}
