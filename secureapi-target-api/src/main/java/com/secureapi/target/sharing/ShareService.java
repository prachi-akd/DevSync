package com.secureapi.target.sharing;

import com.secureapi.target.auth.CurrentUser;
import com.secureapi.target.common.BadRequestException;
import com.secureapi.target.common.ForbiddenOperationException;
import com.secureapi.target.common.ResourceNotFoundException;
import com.secureapi.target.sharing.dto.ShareRequest;
import com.secureapi.target.sharing.dto.ShareResponse;
import com.secureapi.target.student.Student;
import com.secureapi.target.student.StudentFinder;
import com.secureapi.target.user.AppUser;
import com.secureapi.target.user.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Share management is always enforced securely (owner or admin only). It is part of the
 * experimental setup, not of the vulnerable scenario matrix.
 */
@Service
@Transactional
public class ShareService {

	private final StudentShareRepository shares;
	private final StudentFinder students;
	private final UserRepository users;

	public ShareService(StudentShareRepository shares, StudentFinder students, UserRepository users) {
		this.shares = shares;
		this.students = students;
		this.users = users;
	}

	@Transactional(readOnly = true)
	public List<ShareResponse> list(CurrentUser user, String rawStudentId) {
		Student student = requireManageable(user, rawStudentId);
		return shares.findAllByStudentIdOrderByIdAsc(student.getId()).stream().map(ShareResponse::from).toList();
	}

	public ShareResponse grant(CurrentUser user, String rawStudentId, ShareRequest request) {
		Student student = requireManageable(user, rawStudentId);
		if (student.isOwnedBy(request.userId())) {
			throw new BadRequestException("A student cannot be shared with its owner");
		}
		AppUser grantee = users.findById(request.userId())
				.orElseThrow(() -> new BadRequestException("userId does not reference an existing user"));
		StudentShare share = shares.findByStudentIdAndSharedWithId(student.getId(), grantee.getId())
				.orElseGet(() -> new StudentShare(student, grantee, request.permission()));
		share.setPermission(request.permission());
		return ShareResponse.from(shares.save(share));
	}

	public void revoke(CurrentUser user, String rawStudentId, Long granteeId) {
		Student student = requireManageable(user, rawStudentId);
		StudentShare share = shares.findByStudentIdAndSharedWithId(student.getId(), granteeId)
				.orElseThrow(() -> new ResourceNotFoundException("Share not found"));
		shares.delete(share);
	}

	private Student requireManageable(CurrentUser user, String rawStudentId) {
		Student student = students.require(rawStudentId);
		if (!user.isAdmin() && !student.isOwnedBy(user.id())) {
			throw new ForbiddenOperationException("Only the owner can manage sharing for this student");
		}
		return student;
	}
}
