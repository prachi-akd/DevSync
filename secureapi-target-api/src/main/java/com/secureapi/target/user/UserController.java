package com.secureapi.target.user;

import com.secureapi.target.auth.CurrentUser;
import com.secureapi.target.common.AuthenticationFailedException;
import com.secureapi.target.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users")
public class UserController {

	private final UserRepository users;

	public UserController(UserRepository users) {
		this.users = users;
	}

	@GetMapping("/me")
	@Transactional(readOnly = true)
	@Operation(operationId = "getCurrentUser", summary = "Profile of the authenticated user (identifies which account a token belongs to)")
	public UserResponse me(CurrentUser currentUser) {
		return users.findById(currentUser.id())
				.map(UserResponse::from)
				.orElseThrow(() -> new AuthenticationFailedException("Token user no longer exists"));
	}
}
