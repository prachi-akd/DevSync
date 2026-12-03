package com.secureapi.target.authorization;

import com.secureapi.target.auth.CurrentUser;
import com.secureapi.target.sharing.StudentShare;
import com.secureapi.target.sharing.StudentShareRepository;
import com.secureapi.target.student.Student;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * The intended (correct) object-level authorization rules. This is the ground truth against which
 * scanner findings are evaluated, independent of whichever scenario is currently active.
 *
 * <ul>
 * <li>Admins may perform every action.</li>
 * <li>Owners may perform every action on their own students.</li>
 * <li>A READ share grants GET; a WRITE share grants GET, PUT and PATCH.</li>
 * <li>DELETE is reserved for the owner.</li>
 * </ul>
 */
@Component
public class OwnershipPolicy {

	private final StudentShareRepository shares;

	public OwnershipPolicy(StudentShareRepository shares) {
		this.shares = shares;
	}

	public boolean isLegitimate(CurrentUser user, Student student, ResourceAction action) {
		if (user.isAdmin() || student.isOwnedBy(user.id())) {
			return true;
		}
		Optional<StudentShare> share = shares.findByStudentIdAndSharedWithId(student.getId(), user.id());
		return switch (action) {
			case READ -> share.isPresent();
			case UPDATE, PATCH -> share.map(s -> s.getPermission().allowsWrite()).orElse(false);
			case DELETE -> false;
			case LIST, CREATE -> throw new IllegalArgumentException(action + " is not an object-level action");
		};
	}

	public boolean isLegitimateOwnerAssignment(CurrentUser user, Long requestedOwnerId) {
		return requestedOwnerId == null || user.isAdmin() || requestedOwnerId.equals(user.id());
	}
}
