package com.secureapi.target.student;

import com.secureapi.target.common.ResourceNotFoundException;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class StudentFinder {

	private final StudentRepository students;

	public StudentFinder(StudentRepository students) {
		this.students = students;
	}

	public Student require(String rawId) {
		return require(StudentReference.parse(rawId));
	}

	public Student require(StudentReference reference) {
		Optional<Student> student = switch (reference) {
			case StudentReference.ById byId -> students.findById(byId.id());
			case StudentReference.ByPublicId byPublicId -> students.findByPublicId(byPublicId.publicId());
		};
		return student.orElseThrow(ResourceNotFoundException::student);
	}
}
