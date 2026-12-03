package com.secureapi.scanner.auth;

import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.user.ScannerUserRepository;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

@Component
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

	private final ScannerUserRepository users;

	public CurrentUserArgumentResolver(ScannerUserRepository users) {
		this.users = users;
	}

	@Override
	public boolean supportsParameter(MethodParameter parameter) {
		return CurrentUser.class.equals(parameter.getParameterType());
	}

	@Override
	public CurrentUser resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
			NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (!(authentication instanceof JwtAuthenticationToken jwt)) {
			throw ApiException.unauthorized("Authentication required");
		}
		long userId;
		try {
			userId = Long.parseLong(jwt.getToken().getSubject());
		}
		catch (NumberFormatException ex) {
			throw ApiException.unauthorized("Invalid token subject");
		}
		return users.findById(userId).map(CurrentUser::from)
				.orElseThrow(() -> ApiException.unauthorized("Session user no longer exists"));
	}
}
