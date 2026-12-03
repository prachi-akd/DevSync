package com.secureapi.target.student;

import com.secureapi.target.auth.CurrentUser;
import com.secureapi.target.authorization.AccessGuard;
import com.secureapi.target.authorization.ResourceAction;
import com.secureapi.target.common.BadRequestException;
import com.secureapi.target.sharing.StudentShareRepository;
import com.secureapi.target.student.dto.CreateStudentRequest;
import com.secureapi.target.student.dto.PatchStudentRequest;
import com.secureapi.target.student.dto.StudentLookupRequest;
import com.secureapi.target.student.dto.StudentResponse;
import com.secureapi.target.student.dto.UpdateStudentRequest;
import com.secureapi.target.user.AppUser;
import com.secureapi.target.user.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class StudentService {

	private final StudentRepository students;
	private final StudentFinder finder;
	private final StudentShareRepository shares;
	private final UserRepository users;
	private final StudentIdAllocator idAllocator;
	private final AccessGuard guard;

	public StudentService(StudentRepository students, StudentFinder finder, StudentShareRepository shares,
			UserRepository users, StudentIdAllocator idAllocator, AccessGuard guard) {
		this.students = students;
		this.finder = finder;
		this.shares = shares;
		this.users = users;
		this.idAllocator = idAllocator;
		this.guard = guard;
	}

	@Transactional(readOnly = true)
	public List<StudentResponse> list(CurrentUser user) {
		List<Student> result = guard.canListAllStudents(user)
				? students.findAllByOrderByIdAsc()
				: students.findAccessibleBy(user.id());
		return result.stream().map(StudentResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public StudentResponse get(CurrentUser user, String rawId) {
		return read(user, StudentReference.parse(rawId));
	}

	@Transactional(readOnly = true)
	public StudentResponse lookup(CurrentUser user, StudentLookupRequest request) {
		StudentReference reference = request.studentId() != null
				? new StudentReference.ById(request.studentId())
				: new StudentReference.ByPublicId(request.publicId());
		return read(user, reference);
	}

	public StudentResponse create(CurrentUser user, CreateStudentRequest request) {
		guard.checkOwnerAssignment(user, request.ownerId());
		Long ownerId = request.ownerId() != null ? request.ownerId() : user.id();
		AppUser owner = users.findById(ownerId)
				.orElseThrow(() -> new BadRequestException("ownerId does not reference an existing user"));
		Student student = new Student(idAllocator.nextId(), UUID.randomUUID(), owner, request.toDetails());
		return StudentResponse.from(students.saveAndFlush(student));
	}

	public StudentResponse replace(CurrentUser user, String rawId, UpdateStudentRequest request) {
		Student student = finder.require(rawId);
		guard.checkObjectAccess(user, student, ResourceAction.UPDATE);
		student.replaceDetails(request.toDetails());
		return StudentResponse.from(students.saveAndFlush(student));
	}

	public StudentResponse patch(CurrentUser user, String rawId, PatchStudentRequest request) {
		Student student = finder.require(rawId);
		guard.checkObjectAccess(user, student, ResourceAction.PATCH);
		StudentPatch patch = request.toPatch();
		if (patch.isEmpty()) {
			throw new BadRequestException("PATCH body must contain at least one field");
		}
		student.applyPatch(patch);
		return StudentResponse.from(students.saveAndFlush(student));
	}

	public void delete(CurrentUser user, String rawId) {
		Student student = finder.require(rawId);
		guard.checkObjectAccess(user, student, ResourceAction.DELETE);
		shares.deleteAllByStudentId(student.getId());
		students.delete(student);
	}

	private StudentResponse read(CurrentUser user, StudentReference reference) {
		Student student = finder.require(reference);
		guard.checkObjectAccess(user, student, ResourceAction.READ);
		return StudentResponse.from(student);
	}
}
