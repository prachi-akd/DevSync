package com.secureapi.scanner.ownership.declaration;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OwnershipDeclarationRepository extends JpaRepository<OwnershipDeclaration, Long> {

	List<OwnershipDeclaration> findAllByTargetIdOrderByResourcePathAscObjectIdAsc(Long targetId);

	Optional<OwnershipDeclaration> findByIdAndTargetId(Long id, Long targetId);

	boolean existsByTargetIdAndResourcePathAndObjectId(Long targetId, String resourcePath, String objectId);

	void deleteAllByTargetId(Long targetId);
}
