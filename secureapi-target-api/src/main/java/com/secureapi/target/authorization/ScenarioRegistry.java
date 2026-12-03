package com.secureapi.target.authorization;

import com.secureapi.target.config.TargetProperties;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Holds the active scenario; switchable at runtime through the lab endpoints. */
@Component
public class ScenarioRegistry {

	private static final Logger log = LoggerFactory.getLogger(ScenarioRegistry.class);

	private final Scenario configuredDefault;
	private final AtomicReference<Scenario> current;

	public ScenarioRegistry(TargetProperties properties) {
		TargetProperties.ScenarioSettings settings = properties.scenario();
		this.configuredDefault = Scenario.of(settings.preset(), settings.denialStyle(), settings.overrides());
		this.current = new AtomicReference<>(configuredDefault);
		log.info("Active authorization scenario: {} {}", configuredDefault.preset(), configuredDefault.modes());
	}

	public Scenario current() {
		return current.get();
	}

	public Scenario apply(Scenario scenario) {
		current.set(scenario);
		log.info("Authorization scenario switched to {} {} (denial style {})", scenario.preset(), scenario.modes(),
				scenario.denialStyle());
		return scenario;
	}

	public Scenario restoreDefault() {
		return apply(configuredDefault);
	}
}
