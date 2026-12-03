package com.secureapi.scanner.scan;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScanRepository extends JpaRepository<Scan, Long> {

	List<Scan> findAllByOrderByCreatedAtDesc();

	List<Scan> findAllByOwnerUserIdOrderByCreatedAtDesc(Long ownerUserId);

	List<Scan> findAllByTargetIdOrderByCreatedAtDesc(Long targetId);

	List<Scan> findAllByExperimentIdOrderByIdAsc(Long experimentId);

	List<Scan> findAllByStatusIn(Collection<ScanStatus> statuses);

	boolean existsByTargetIdAndStatusIn(Long targetId, Collection<ScanStatus> statuses);
}
