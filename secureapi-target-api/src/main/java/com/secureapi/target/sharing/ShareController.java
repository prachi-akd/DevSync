package com.secureapi.target.sharing;

import com.secureapi.target.auth.CurrentUser;
import com.secureapi.target.sharing.dto.ShareRequest;
import com.secureapi.target.sharing.dto.ShareResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/students/{id}/shares")
@Tag(name = "Sharing", description = "Owner-managed sharing of student records (always enforced)")
public class ShareController {

	private final ShareService service;

	public ShareController(ShareService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(operationId = "listStudentShares", summary = "List users a student is shared with")
	public List<ShareResponse> list(CurrentUser user, @PathVariable String id) {
		return service.list(user, id);
	}

	@PostMapping
	@Operation(operationId = "grantStudentShare", summary = "Share a student with another user (creates or updates the permission)")
	public ShareResponse grant(CurrentUser user, @PathVariable String id, @Valid @RequestBody ShareRequest request) {
		return service.grant(user, id, request);
	}

	@DeleteMapping("/{userId}")
	@Operation(operationId = "revokeStudentShare", summary = "Revoke a user's access to a student")
	public ResponseEntity<Void> revoke(CurrentUser user, @PathVariable String id, @PathVariable Long userId) {
		service.revoke(user, id, userId);
		return ResponseEntity.noContent().build();
	}
}
