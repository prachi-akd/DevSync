package com.secureapi.scanner.experiment;

import com.secureapi.scanner.scan.ScanStatus;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExperimentRepository extends JpaRepository<Experiment, Long> {

	List<Experiment> findAllByOrderByCreatedAtDesc();

	List<Experiment> findAllByOwnerUserIdOrderByCreatedAtDesc(Long ownerUserId);

	List<Experiment> findAllByTargetIdOrderByCreatedAtDesc(Long targetId);

	List<Experiment> findAllByStatusIn(Collection<ScanStatus> statuses);

	boolean existsByTargetIdAndStatusIn(Long targetId, Collection<ScanStatus> statuses);
}
