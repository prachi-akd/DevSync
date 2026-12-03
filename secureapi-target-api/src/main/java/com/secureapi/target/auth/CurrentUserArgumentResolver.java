package com.secureapi.target.auth;

import com.secureapi.target.common.AuthenticationFailedException;
import com.secureapi.target.user.UserRepository;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** Injects {@link CurrentUser} into controller methods from the validated JWT subject. */
@Component
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

	private final UserRepository users;

	public CurrentUserArgumentResolver(UserRepository users) {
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
			throw new AuthenticationFailedException("Authentication required");
		}
		Long userId;
		try {
			userId = Long.valueOf(jwt.getToken().getSubject());
		}
		catch (NumberFormatException ex) {
			throw new AuthenticationFailedException("Invalid token subject");
		}
		return users.findById(userId)
				.map(CurrentUser::from)
				.orElseThrow(() -> new AuthenticationFailedException("Token user no longer exists"));
	}
}
