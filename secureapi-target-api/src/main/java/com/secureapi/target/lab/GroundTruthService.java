package com.secureapi.target.lab;

import com.secureapi.target.auth.CurrentUser;
import com.secureapi.target.authorization.OwnershipPolicy;
import com.secureapi.target.authorization.ResourceAction;
import com.secureapi.target.authorization.Scenario;
import com.secureapi.target.authorization.ScenarioRegistry;
import com.secureapi.target.lab.dto.GroundTruthReport;
import com.secureapi.target.lab.dto.ScenarioResponse;
import com.secureapi.target.student.Student;
import com.secureapi.target.student.StudentRepository;
import com.secureapi.target.user.UserRepository;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GroundTruthService {

	private static final List<ResourceAction> OBJECT_ACTIONS = List.of(ResourceAction.READ, ResourceAction.UPDATE,
			ResourceAction.PATCH, ResourceAction.DELETE);

	private final ScenarioRegistry scenarios;
	private final OwnershipPolicy policy;
	private final UserRepository users;
	private final StudentRepository students;

	public GroundTruthService(ScenarioRegistry scenarios, OwnershipPolicy policy, UserRepository users,
			StudentRepository students) {
		this.scenarios = scenarios;
		this.policy = policy;
		this.users = users;
		this.students = students;
	}

	@Transactional(readOnly = true)
	public GroundTruthReport build() {
		Scenario scenario = scenarios.current();
		List<CurrentUser> testUsers = users.findAll(Sort.by("id")).stream()
				.map(CurrentUser::from)
				.filter(u -> !u.isAdmin())
				.toList();
		List<Student> allStudents = students.findAllByOrderByIdAsc();

		List<GroundTruthReport.OperationStatus> operations = Arrays.stream(ResourceAction.values())
				.map(a -> new GroundTruthReport.OperationStatus(a, a.httpMethod(), a.pathTemplate(), scenario.modeFor(a)))
				.toList();

		List<GroundTruthReport.ObjectAccessExpectation> objectAccess = new ArrayList<>();
		for (CurrentUser user : testUsers) {
			for (Student student : allStudents) {
				for (ResourceAction action : OBJECT_ACTIONS) {
					boolean legitimate = policy.isLegitimate(user, student, action);
					boolean permitted = legitimate || scenario.isVulnerable(action);
					objectAccess.add(new GroundTruthReport.ObjectAccessExpectation(user.id(), user.username(),
							student.getId(), student.getPublicId(), student.getOwner().getId(), action,
							action.httpMethod(), action.pathTemplate(), legitimate, permitted, permitted && !legitimate));
				}
			}
		}

		List<GroundTruthReport.ListExposure> listExposure = testUsers.stream()
				.map(user -> listExposure(user, allStudents, scenario))
				.toList();

		boolean createVulnerable = scenario.isVulnerable(ResourceAction.CREATE);
		List<GroundTruthReport.OwnerAssignment> ownerAssignment = testUsers.stream()
				.map(u -> new GroundTruthReport.OwnerAssignment(u.id(), u.username(), createVulnerable, createVulnerable))
				.toList();

		int legitimateCount = (int) objectAccess.stream().filter(GroundTruthReport.ObjectAccessExpectation::legitimate)
				.count();
		int vulnerableCount = (int) objectAccess.stream().filter(GroundTruthReport.ObjectAccessExpectation::vulnerable)
				.count();
		List<ResourceAction> vulnerableActions = Arrays.stream(ResourceAction.values())
				.filter(scenario::isVulnerable)
				.toList();

		return new GroundTruthReport(ScenarioResponse.from(scenario), operations, objectAccess, listExposure,
				ownerAssignment, new GroundTruthReport.Summary(objectAccess.size(), legitimateCount, vulnerableCount,
						vulnerableActions));
	}

	private GroundTruthReport.ListExposure listExposure(CurrentUser user, List<Student> allStudents,
			Scenario scenario) {
		Set<Long> legitimate = students.findAccessibleBy(user.id()).stream()
				.map(Student::getId)
				.collect(Collectors.toCollection(TreeSet::new));
		List<Long> exposed = scenario.isVulnerable(ResourceAction.LIST)
				? allStudents.stream().map(Student::getId).filter(id -> !legitimate.contains(id)).toList()
				: List.of();
		return new GroundTruthReport.ListExposure(user.id(), user.username(), List.copyOf(legitimate), exposed,
				!exposed.isEmpty());
	}
}
