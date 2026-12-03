package com.secureapi.scanner.account;

import com.secureapi.scanner.common.Json;
import com.secureapi.scanner.crypto.SecretCipher;
import com.secureapi.scanner.http.HttpExchange;
import com.secureapi.scanner.http.HttpExecutor;
import com.secureapi.scanner.http.TestRequest;
import com.secureapi.scanner.target.Target;
import com.secureapi.scanner.target.TargetUrls;
import java.util.function.Function;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** Obtains bearer tokens for target accounts and resolves which target user each token belongs to. */
@Component
public class TargetSessionFactory {

	static final String DEFAULT_USERNAME_FIELD = "username";
	static final String DEFAULT_PASSWORD_FIELD = "password";
	static final String DEFAULT_TOKEN_PATH = "accessToken";
	static final String DEFAULT_IDENTITY_FIELD = "id";

	private final HttpExecutor http;
	private final SecretCipher cipher;

	public TargetSessionFactory(HttpExecutor http, SecretCipher cipher) {
		this.http = http;
		this.cipher = cipher;
	}

	public AccountSession open(Target target, TargetAccount account) {
		return open(target, account, http::send);
	}

	/** Variant that routes requests through a caller-supplied sender (used to count scan traffic). */
	public AccountSession open(Target target, TargetAccount account, Function<TestRequest, HttpExchange> sender) {
		String token = switch (account.getAuthType()) {
			case STATIC_TOKEN -> {
				if (account.getTokenEncrypted() == null) {
					throw new AccountAuthenticationException(account.getLabel() + ": no token configured");
				}
				yield cipher.decrypt(account.getTokenEncrypted());
			}
			case CREDENTIALS -> login(target, account, sender);
		};
		String identity = resolveIdentity(target, account, token, sender);
		return new AccountSession(account.getId(), account.getLabel(), account.getUsername(), account.getRole(), token,
				identity);
	}

	private String login(Target target, TargetAccount account, Function<TestRequest, HttpExchange> sender) {
		if (target.getLoginPath() == null || target.getLoginPath().isBlank()) {
			throw new AccountAuthenticationException("Target has no login path configured");
		}
		if (account.getUsername() == null || account.getPasswordEncrypted() == null) {
			throw new AccountAuthenticationException(account.getLabel() + ": username and password are required");
		}
		ObjectNode body = Json.MAPPER.createObjectNode();
		body.put(orDefault(target.getLoginUsernameField(), DEFAULT_USERNAME_FIELD), account.getUsername());
		body.put(orDefault(target.getLoginPasswordField(), DEFAULT_PASSWORD_FIELD),
				cipher.decrypt(account.getPasswordEncrypted()));

		HttpExchange exchange = sender.apply(TestRequest.of("POST", TargetUrls.join(target.getBaseUrl(),
				target.getLoginPath()), null, Json.write(body)));
		if (exchange.isTransportError()) {
			throw new AccountAuthenticationException(account.getLabel() + ": login request failed (" + exchange.error()
					+ ")");
		}
		if (!exchange.isSuccess()) {
			throw new AccountAuthenticationException(account.getLabel() + ": login rejected with HTTP "
					+ exchange.status());
		}
		JsonNode token = Json.at(parse(exchange.body()), orDefault(target.getTokenJsonPath(), DEFAULT_TOKEN_PATH));
		if (token == null || !token.isString() || token.asString().isBlank()) {
			throw new AccountAuthenticationException(account.getLabel() + ": no token found at '"
					+ orDefault(target.getTokenJsonPath(), DEFAULT_TOKEN_PATH) + "' in the login response");
		}
		return token.asString();
	}

	private String resolveIdentity(Target target, TargetAccount account, String token,
			Function<TestRequest, HttpExchange> sender) {
		if (target.getIdentityPath() == null || target.getIdentityPath().isBlank()) {
			return null;
		}
		HttpExchange exchange = sender.apply(TestRequest.of("GET", TargetUrls.join(target.getBaseUrl(),
				target.getIdentityPath()), token, null));
		if (!exchange.isSuccess()) {
			throw new AccountAuthenticationException(account.getLabel() + ": identity endpoint returned HTTP "
					+ exchange.status());
		}
		return Json.scalar(Json.at(parse(exchange.body()),
				orDefault(target.getIdentityIdField(), DEFAULT_IDENTITY_FIELD)));
	}

	private static JsonNode parse(String body) {
		try {
			return Json.read(body);
		}
		catch (JacksonException ex) {
			return null;
		}
	}

	private static String orDefault(String value, String fallback) {
		return value == null || value.isBlank() ? fallback : value;
	}
}
