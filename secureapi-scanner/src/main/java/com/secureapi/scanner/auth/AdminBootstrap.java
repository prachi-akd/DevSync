package com.secureapi.scanner.auth;

import com.secureapi.scanner.config.ScannerProperties;
import com.secureapi.scanner.user.Role;
import com.secureapi.scanner.user.ScannerUser;
import com.secureapi.scanner.user.ScannerUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Creates the first administrator when the user table is empty and a bootstrap password is configured. */
@Component
public class AdminBootstrap implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

	private final ScannerUserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final ScannerProperties.Bootstrap settings;

	public AdminBootstrap(ScannerUserRepository users, PasswordEncoder passwordEncoder, ScannerProperties properties) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.settings = properties.bootstrap();
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (!settings.enabled() || users.count() > 0) {
			return;
		}
		if (settings.password() == null || settings.password().isBlank()) {
			log.warn("No scanner users exist and SCANNER_ADMIN_PASSWORD is not set; register through the UI");
			return;
		}
		users.save(new ScannerUser(settings.username(), settings.email(), passwordEncoder.encode(settings.password()),
				Role.ADMIN));
		log.info("Created bootstrap administrator '{}'", settings.username());
	}
}
