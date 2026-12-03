package com.secureapi.scanner.spec;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApiEndpointRepository extends JpaRepository<ApiEndpoint, Long> {

	List<ApiEndpoint> findAllByTargetIdOrderByPathAscMethodAsc(Long targetId);

	Optional<ApiEndpoint> findByIdAndTargetId(Long id, Long targetId);

	long countByTargetId(Long targetId);

	@Modifying
	@Query("delete from ApiEndpoint e where e.targetId = :targetId")
	void deleteAllByTargetId(@Param("targetId") Long targetId);
}
