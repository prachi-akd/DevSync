package com.secureapi.target.config;

import com.secureapi.target.auth.CurrentUser;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

	private static final String BEARER = "bearerAuth";

	static {
		SpringDocUtils.getConfig().addRequestWrapperToIgnore(CurrentUser.class);
	}

	@Bean
	OpenAPI targetOpenApi() {
		return new OpenAPI()
				.info(new Info().title("SecureAPI Target API")
						.version("1.0.0")
						.description("Controlled Student Management API with configurable Broken Object Level "
								+ "Authorization (BOLA) scenarios. For authorized security research only."))
				.components(new Components().addSecuritySchemes(BEARER,
						new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
				.addSecurityItem(new SecurityRequirement().addList(BEARER));
	}

	/**
	 * Optional target-supplied ownership hint ({@code x-secureapi-ownership}) consumed by the
	 * ownership-aware scanner; generic scanners ignore unknown extensions.
	 */
	@Bean
	OpenApiCustomizer ownershipExtensionCustomizer() {
		return openApi -> {
			if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
				return;
			}
			Schema<?> student = openApi.getComponents().getSchemas().get("StudentResponse");
			if (student != null) {
				student.addExtension("x-secureapi-ownership", Map.of(
						"resource", "student",
						"ownerField", "ownerId",
						"ownerReference", "/api/users/me#id",
						"identifierFields", List.of("id", "publicId")));
			}
		};
	}
}
