package com.secureapi.target.config;

import com.secureapi.target.authorization.AuthorizationMode;
import com.secureapi.target.authorization.DenialStyle;
import com.secureapi.target.authorization.ResourceAction;
import com.secureapi.target.authorization.ScenarioPreset;
import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "target")
public record TargetProperties(
		@DefaultValue Jwt jwt,
		@DefaultValue Lab lab,
		@DefaultValue ScenarioSettings scenario,
		@DefaultValue Seed seed) {

	public record Jwt(
			@DefaultValue("secureapi-target-api") String issuer,
			String secret,
			@DefaultValue("60m") Duration ttl) {
	}

	public record Lab(@DefaultValue("true") boolean resetOnStartup) {
	}

	public record ScenarioSettings(
			@DefaultValue("SECURE") ScenarioPreset preset,
			@DefaultValue("FORBIDDEN") DenialStyle denialStyle,
			Map<ResourceAction, AuthorizationMode> overrides) {

		public Map<ResourceAction, AuthorizationMode> overrides() {
			return overrides == null ? Map.of() : overrides;
		}
	}

	public record Seed(Map<String, String> passwords) {

		public Map<String, String> passwords() {
			return passwords == null ? Map.of() : passwords;
		}
	}
}
