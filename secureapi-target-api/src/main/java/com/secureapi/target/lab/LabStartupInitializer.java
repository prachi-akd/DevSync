package com.secureapi.target.lab;

import com.secureapi.target.config.TargetProperties;
import com.secureapi.target.user.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class LabStartupInitializer implements ApplicationRunner {

	private final LabDataService labData;
	private final UserRepository users;
	private final boolean resetOnStartup;

	public LabStartupInitializer(LabDataService labData, UserRepository users, TargetProperties properties) {
		this.labData = labData;
		this.users = users;
		this.resetOnStartup = properties.lab().resetOnStartup();
	}

	@Override
	public void run(ApplicationArguments args) {
		if (resetOnStartup || users.count() == 0) {
			labData.reset();
		}
	}
}
