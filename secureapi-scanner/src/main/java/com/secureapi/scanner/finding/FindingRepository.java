package com.secureapi.scanner.finding;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FindingRepository extends JpaRepository<Finding, Long> {

	List<Finding> findAllByScanIdOrderByIdAsc(Long scanId);

	List<Finding> findAllByRunIdOrderByIdAsc(Long runId);

	List<Finding> findAllByScanIdInOrderByIdAsc(Collection<Long> scanIds);

	void deleteAllByScanId(Long scanId);
}
