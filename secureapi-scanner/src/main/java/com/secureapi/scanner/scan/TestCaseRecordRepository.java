package com.secureapi.scanner.scan;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TestCaseRecordRepository extends JpaRepository<TestCaseRecord, Long> {

	Page<TestCaseRecord> findAllByRunIdOrderBySequenceAsc(Long runId, Pageable pageable);

	List<TestCaseRecord> findAllByScanIdOrderByIdAsc(Long scanId);

	void deleteAllByScanId(Long scanId);
}
