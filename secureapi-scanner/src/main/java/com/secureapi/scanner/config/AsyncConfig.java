package com.secureapi.scanner.config;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration(proxyBeanMethods = false)
public class AsyncConfig {

	public static final String SCAN_EXECUTOR = "scanExecutor";

	/**
	 * Scans run one at a time per worker. Two workers keep the UI responsive while bounding load on
	 * target APIs; extra scans wait in the queue.
	 */
	@Bean(name = SCAN_EXECUTOR)
	Executor scanExecutor() {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(2);
		executor.setMaxPoolSize(2);
		executor.setQueueCapacity(50);
		executor.setThreadNamePrefix("scan-");
		executor.initialize();
		return executor;
	}
}
