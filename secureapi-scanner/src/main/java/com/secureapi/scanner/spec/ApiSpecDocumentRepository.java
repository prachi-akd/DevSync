package com.secureapi.scanner.spec;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiSpecDocumentRepository extends JpaRepository<ApiSpecDocument, Long> {

	Optional<ApiSpecDocument> findFirstByTargetIdOrderByImportedAtDesc(Long targetId);

	List<ApiSpecDocument> findAllByTargetIdOrderByImportedAtDesc(Long targetId);

	void deleteAllByTargetId(Long targetId);
}
