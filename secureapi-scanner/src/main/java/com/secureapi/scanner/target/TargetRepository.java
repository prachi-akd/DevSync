package com.secureapi.scanner.target;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TargetRepository extends JpaRepository<Target, Long> {

	List<Target> findAllByOwnerUserIdOrderByCreatedAtDesc(Long ownerUserId);

	List<Target> findAllByOrderByCreatedAtDesc();

	long countByOwnerUserId(Long ownerUserId);
}
