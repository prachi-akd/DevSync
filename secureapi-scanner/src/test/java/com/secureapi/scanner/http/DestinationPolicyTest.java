package com.secureapi.scanner.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.api.Test;

class DestinationPolicyTest {

	@Test
	void metadataServiceIsAlwaysRefused() {
		DestinationPolicy permissive = new DestinationPolicy(true);
		assertThat(permissive.check(URI.create("http://169.254.169.254/latest/meta-data/"))).contains("link-local");
		assertThat(permissive.check(URI.create("http://0.0.0.0:8080/"))).isNotNull();
	}

	@Test
	void privateNetworksDependOnConfiguration() {
		assertThat(new DestinationPolicy(true).check(URI.create("http://127.0.0.1:8081/api"))).isNull();
		assertThat(new DestinationPolicy(false).check(URI.create("http://127.0.0.1:8081/api"))).contains("private");
		assertThat(new DestinationPolicy(false).check(URI.create("http://10.0.0.5/api"))).contains("private");
	}

	@Test
	void onlyHttpSchemes() {
		assertThat(new DestinationPolicy(true).check(URI.create("file:///etc/passwd"))).isNotNull();
		assertThat(new DestinationPolicy(true).check(URI.create("ftp://example.org/x"))).isNotNull();
	}
}
