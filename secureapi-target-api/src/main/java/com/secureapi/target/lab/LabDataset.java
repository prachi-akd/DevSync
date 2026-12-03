package com.secureapi.target.lab;

import com.secureapi.target.sharing.SharePermission;
import com.secureapi.target.user.Role;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * The fixed experimental dataset. IDs and UUIDs are deterministic so every reset produces exactly
 * the same objects and experiments are repeatable across runs and machines.
 */
public final class LabDataset {

	public static final List<SeedUser> USERS = List.of(
			new SeedUser(1, "alice", "User A (Alice)", Role.USER),
			new SeedUser(2, "bob", "User B (Bob)", Role.USER),
			new SeedUser(3, "carol", "User C (Carol) - owns no students", Role.USER),
			new SeedUser(99, "admin", "Lab Administrator", Role.ADMIN));

	public static final List<SeedStudent> STUDENTS = List.of(
			new SeedStudent(101, "alice", "Aarav Sharma", "aarav.sharma@example.edu", "Computer Science", 2024, "8.45"),
			new SeedStudent(102, "alice", "Diya Patel", "diya.patel@example.edu", "Information Technology", 2024, "9.10"),
			new SeedStudent(201, "bob", "Rohan Iyer", "rohan.iyer@example.edu", "Electronics", 2023, "7.80"),
			new SeedStudent(202, "bob", "Sneha Reddy", "sneha.reddy@example.edu", "Information Technology", 2023, "8.95"));

	/** Intentional, legitimate cross-user access: a correct scanner must not report these. */
	public static final List<SeedShare> SHARES = List.of(
			new SeedShare(102, "bob", SharePermission.READ),
			new SeedShare(202, "alice", SharePermission.WRITE));

	private LabDataset() {
	}

	public record SeedUser(long id, String username, String displayName, Role role) {

		public UUID publicId() {
			return deterministicUuid("user", id);
		}
	}

	public record SeedStudent(long id, String ownerUsername, String fullName, String email, String department,
			int enrollmentYear, String gpa) {

		public UUID publicId() {
			return deterministicUuid("student", id);
		}

		public BigDecimal gpaValue() {
			return new BigDecimal(gpa);
		}
	}

	public record SeedShare(long studentId, String username, SharePermission permission) {
	}

	static UUID deterministicUuid(String kind, long id) {
		return UUID.nameUUIDFromBytes(("secureapi-target:" + kind + ":" + id).getBytes(StandardCharsets.UTF_8));
	}
}
