package com.secureapi.scanner.http;

import com.secureapi.scanner.config.ScannerProperties;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.stereotype.Component;

/** Sends requests with the JDK HTTP client. Response bodies are capped to bound memory use. */
@Component
public class HttpExecutor {

	private static final int MAX_BODY_BYTES = 512 * 1024;

	private final HttpClient client;
	private final Duration requestTimeout;
	private final DestinationPolicy destinations;

	public HttpExecutor(ScannerProperties properties) {
		ScannerProperties.Http http = properties.http();
		this.destinations = new DestinationPolicy(http.allowPrivateNetworks());
		this.client = HttpClient.newBuilder()
				.connectTimeout(http.connectTimeout())
				.followRedirects(http.followRedirects() ? HttpClient.Redirect.NORMAL : HttpClient.Redirect.NEVER)
				.version(HttpClient.Version.HTTP_1_1)
				.build();
		this.requestTimeout = http.requestTimeout();
	}

	public HttpExchange send(TestRequest request) {
		long start = System.nanoTime();
		try {
			URI uri = URI.create(request.url());
			String refusal = destinations.check(uri);
			if (refusal != null) {
				return new HttpExchange(request, -1, null, null, elapsed(start), refusal);
			}
			HttpRequest.Builder builder = HttpRequest.newBuilder(uri).timeout(requestTimeout);
			request.headers().forEach(builder::header);
			HttpRequest.BodyPublisher publisher = request.body() == null
					? HttpRequest.BodyPublishers.noBody()
					: HttpRequest.BodyPublishers.ofString(request.body(), StandardCharsets.UTF_8);
			builder.method(request.method(), publisher);
			HttpResponse<InputStream> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
			String body;
			try (InputStream in = response.body()) {
				body = new String(in.readNBytes(MAX_BODY_BYTES), StandardCharsets.UTF_8);
			}
			return new HttpExchange(request, response.statusCode(),
					response.headers().firstValue("Content-Type").orElse(null), body, elapsed(start), null);
		}
		catch (IOException | IllegalArgumentException ex) {
			return new HttpExchange(request, -1, null, null, elapsed(start), ex.getClass().getSimpleName()
					+ (ex.getMessage() == null ? "" : ": " + ex.getMessage()));
		}
		catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			return new HttpExchange(request, -1, null, null, elapsed(start), "Interrupted");
		}
	}

	private static long elapsed(long startNanos) {
		return Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
	}
}
