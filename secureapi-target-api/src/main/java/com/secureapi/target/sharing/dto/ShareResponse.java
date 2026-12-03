package com.secureapi.target.sharing.dto;

import com.secureapi.target.sharing.SharePermission;
import com.secureapi.target.sharing.StudentShare;

public record ShareResponse(Long studentId, Long userId, String username, SharePermission permission) {

	public static ShareResponse from(StudentShare share) {
		return new ShareResponse(share.getStudent().getId(), share.getSharedWith().getId(),
				share.getSharedWith().getUsername(), share.getPermission());
	}
}
