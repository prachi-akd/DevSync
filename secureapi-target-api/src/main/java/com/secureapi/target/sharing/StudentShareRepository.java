package com.secureapi.target.sharing;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentShareRepository extends JpaRepository<StudentShare, Long> {

	Optional<StudentShare> findByStudentIdAndSharedWithId(Long studentId, Long userId);

	List<StudentShare> findAllByStudentIdOrderByIdAsc(Long studentId);

	@Modifying
	@Query("delete from StudentShare sh where sh.student.id = :studentId")
	void deleteAllByStudentId(@Param("studentId") Long studentId);
}
