package com.secureapi.target.lab;

import com.secureapi.target.config.TargetProperties;
import com.secureapi.target.lab.dto.ResetSummary;
import com.secureapi.target.sharing.StudentShare;
import com.secureapi.target.sharing.StudentShareRepository;
import com.secureapi.target.student.Student;
import com.secureapi.target.student.StudentDetails;
import com.secureapi.target.student.StudentIdAllocator;
import com.secureapi.target.student.StudentRepository;
import com.secureapi.target.user.AppUser;
import com.secureapi.target.user.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Wipes all lab data and restores {@link LabDataset} so every experiment starts from the same state. */
@Service
public class LabDataService {

	private static final Logger log = LoggerFactory.getLogger(LabDataService.class);

	private final UserRepository users;
	private final StudentRepository students;
	private final StudentShareRepository shares;
	private final StudentIdAllocator idAllocator;
	private final EntityManager entityManager;
	private final PasswordEncoder passwordEncoder;
	private final Map<String, String> passwords;
	private final Map<String, String> passwordHashCache = new ConcurrentHashMap<>();

	public LabDataService(UserRepository users, StudentRepository students, StudentShareRepository shares,
			StudentIdAllocator idAllocator, EntityManager entityManager, PasswordEncoder passwordEncoder,
			TargetProperties properties) {
		this.users = users;
		this.students = students;
		this.shares = shares;
		this.idAllocator = idAllocator;
		this.entityManager = entityManager;
		this.passwordEncoder = passwordEncoder;
		this.passwords = properties.seed().passwords();
	}

	@Transactional
	public ResetSummary reset() {
		shares.deleteAllInBatch();
		students.deleteAllInBatch();
		users.deleteAllInBatch();
		entityManager.flush();
		entityManager.clear();

		Map<String, AppUser> usersByName = new HashMap<>();
		for (LabDataset.SeedUser seed : LabDataset.USERS) {
			AppUser user = new AppUser(seed.id(), seed.publicId(), seed.username(), passwordHash(seed.username()),
					seed.displayName(), seed.role());
			usersByName.put(seed.username(), users.save(user));
		}

		Map<Long, Student> studentsById = new HashMap<>();
		for (LabDataset.SeedStudent seed : LabDataset.STUDENTS) {
			StudentDetails details = new StudentDetails(seed.fullName(), seed.email(), seed.department(),
					seed.enrollmentYear(), seed.gpaValue());
			Student student = new Student(seed.id(), seed.publicId(), usersByName.get(seed.ownerUsername()), details);
			studentsById.put(seed.id(), students.save(student));
		}

		for (LabDataset.SeedShare seed : LabDataset.SHARES) {
			shares.save(new StudentShare(studentsById.get(seed.studentId()), usersByName.get(seed.username()),
					seed.permission()));
		}
		entityManager.flush();
		idAllocator.reset();

		ResetSummary summary = new ResetSummary(LabDataset.USERS.size(), LabDataset.STUDENTS.size(),
				LabDataset.SHARES.size());
		log.info("Lab dataset reset: {}", summary);
		return summary;
	}

	private String passwordHash(String username) {
		return passwordHashCache.computeIfAbsent(username, name -> {
			String password = passwords.get(name);
			if (password == null || password.isBlank()) {
				throw new IllegalStateException("Missing target.seed.passwords." + name);
			}
			return passwordEncoder.encode(password);
		});
	}
}
