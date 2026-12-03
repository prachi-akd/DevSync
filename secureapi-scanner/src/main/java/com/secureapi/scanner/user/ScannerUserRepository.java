package com.secureapi.scanner.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScannerUserRepository extends JpaRepository<ScannerUser, Long> {

	Optional<ScannerUser> findByUsername(String username);

	boolean existsByUsername(String username);

	boolean existsByEmail(String email);
}
