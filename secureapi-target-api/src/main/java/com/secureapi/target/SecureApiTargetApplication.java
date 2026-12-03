package com.secureapi.target;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SecureApiTargetApplication {

	public static void main(String[] args) {
		SpringApplication.run(SecureApiTargetApplication.class, args);
	}
}
