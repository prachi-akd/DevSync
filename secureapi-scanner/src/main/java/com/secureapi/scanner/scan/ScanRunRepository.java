package com.secureapi.scanner.scan;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScanRunRepository extends JpaRepository<ScanRun, Long> {

	List<ScanRun> findAllByScanIdOrderByIdAsc(Long scanId);

	List<ScanRun> findAllByScanIdInOrderByIdAsc(Collection<Long> scanIds);

	void deleteAllByScanId(Long scanId);
}
