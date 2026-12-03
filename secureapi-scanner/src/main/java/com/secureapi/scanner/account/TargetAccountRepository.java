package com.secureapi.scanner.account;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TargetAccountRepository extends JpaRepository<TargetAccount, Long> {

	List<TargetAccount> findAllByTargetIdOrderByIdAsc(Long targetId);

	List<TargetAccount> findAllByTargetIdAndRoleOrderByIdAsc(Long targetId, AccountRole role);

	Optional<TargetAccount> findByIdAndTargetId(Long id, Long targetId);

	boolean existsByTargetIdAndLabel(Long targetId, String label);

	long countByTargetId(Long targetId);

	void deleteAllByTargetId(Long targetId);
}
