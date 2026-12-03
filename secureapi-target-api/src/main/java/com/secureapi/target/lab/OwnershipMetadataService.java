package com.secureapi.target.lab;

import com.secureapi.target.authorization.ResourceAction;
import com.secureapi.target.lab.dto.OwnershipMetadataResponse;
import com.secureapi.target.sharing.StudentShare;
import com.secureapi.target.sharing.StudentShareRepository;
import com.secureapi.target.student.StudentRepository;
import com.secureapi.target.user.UserRepository;
import com.secureapi.target.user.dto.UserResponse;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnershipMetadataService {

	private final UserRepository users;
	private final StudentRepository students;
	private final StudentShareRepository shares;

	public OwnershipMetadataService(UserRepository users, StudentRepository students, StudentShareRepository shares) {
		this.users = users;
		this.students = students;
		this.shares = shares;
	}

	@Transactional(readOnly = true)
	public OwnershipMetadataResponse describe() {
		Map<Long, List<OwnershipMetadataResponse.Grant>> grantsByStudent = shares.findAll(Sort.by("id")).stream()
				.collect(Collectors.groupingBy((StudentShare s) -> s.getStudent().getId(),
						Collectors.mapping(s -> new OwnershipMetadataResponse.Grant(s.getSharedWith().getId(),
								s.getPermission()), Collectors.toList())));

		List<OwnershipMetadataResponse.ResourceOwnership> resources = students.findAllByOrderByIdAsc().stream()
				.map(s -> new OwnershipMetadataResponse.ResourceOwnership("student",
						ResourceAction.READ.pathTemplate(), s.getId(), s.getPublicId(), s.getOwner().getId(),
						grantsByStudent.getOrDefault(s.getId(), List.of())))
				.toList();

		List<UserResponse> userList = users.findAll(Sort.by("id")).stream().map(UserResponse::from).toList();
		return new OwnershipMetadataResponse(userList, resources);
	}
}
