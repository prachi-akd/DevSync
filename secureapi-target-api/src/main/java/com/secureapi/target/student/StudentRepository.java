package com.secureapi.target.student;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentRepository extends JpaRepository<Student, Long> {

	Optional<Student> findByPublicId(UUID publicId);

	List<Student> findAllByOrderByIdAsc();

	@Query("""
			select distinct s from Student s
			left join StudentShare sh on sh.student = s and sh.sharedWith.id = :userId
			where s.owner.id = :userId or sh.id is not null
			order by s.id""")
	List<Student> findAccessibleBy(@Param("userId") Long userId);

	@Query("select coalesce(max(s.id), 0) from Student s")
	long findMaxId();
}
