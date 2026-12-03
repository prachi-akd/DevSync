package com.secureapi.target.student;

import org.springframework.stereotype.Component;

/**
 * Assigns integer IDs for newly created students. New records start at {@value #FIRST_DYNAMIC_ID}
 * so they never collide with the fixed seeded IDs (101, 102, 201, ...).
 */
@Component
public class StudentIdAllocator {

	static final long FIRST_DYNAMIC_ID = 1001;

	private final StudentRepository students;
	private long next = -1;

	public StudentIdAllocator(StudentRepository students) {
		this.students = students;
	}

	public synchronized long nextId() {
		if (next < 0) {
			next = Math.max(students.findMaxId() + 1, FIRST_DYNAMIC_ID);
		}
		return next++;
	}

	public synchronized void reset() {
		next = -1;
	}
}
