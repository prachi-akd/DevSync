package com.secureapi.target.lab.dto;

import com.secureapi.target.sharing.SharePermission;
import com.secureapi.target.user.dto.UserResponse;
import java.util.List;
import java.util.UUID;

/** Optional ownership metadata the target exposes to the scanner's ownership-aware analysis. */
public record OwnershipMetadataResponse(List<UserResponse> users, List<ResourceOwnership> resources) {

	public record ResourceOwnership(String resourceType, String pathTemplate, Long id, UUID publicId, Long ownerId,
			List<Grant> sharedWith) {
	}

	public record Grant(Long userId, SharePermission permission) {
	}
}
