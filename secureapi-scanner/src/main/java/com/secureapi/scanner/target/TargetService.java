package com.secureapi.scanner.target;

import com.secureapi.scanner.account.AccountRole;
import com.secureapi.scanner.account.TargetAccountRepository;
import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.spec.ApiEndpointRepository;
import com.secureapi.scanner.target.dto.TargetRequest;
import com.secureapi.scanner.target.dto.TargetResponse;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TargetService {

	private final TargetRepository targets;
	private final ApiEndpointRepository endpoints;
	private final TargetAccountRepository accounts;
	private final ApplicationEventPublisher events;

	public TargetService(TargetRepository targets, ApiEndpointRepository endpoints, TargetAccountRepository accounts,
			ApplicationEventPublisher events) {
		this.targets = targets;
		this.endpoints = endpoints;
		this.accounts = accounts;
		this.events = events;
	}

	/**
	 * Loads a target the caller may use. Targets of other researchers are reported as not found so
	 * their existence is not disclosed.
	 */
	@Transactional(readOnly = true)
	public Target requireAccessible(CurrentUser user, Long targetId) {
		return targets.findById(targetId)
				.filter(t -> user.isAdmin() || t.getOwnerUserId().equals(user.id()))
				.orElseThrow(() -> ApiException.notFound("Target not found"));
	}

	@Transactional(readOnly = true)
	public List<TargetResponse> list(CurrentUser user) {
		List<Target> result = user.isAdmin() ? targets.findAllByOrderByCreatedAtDesc()
				: targets.findAllByOwnerUserIdOrderByCreatedAtDesc(user.id());
		return result.stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public TargetResponse get(CurrentUser user, Long targetId) {
		return toResponse(requireAccessible(user, targetId));
	}

	public TargetResponse create(CurrentUser user, TargetRequest request) {
		Target target = new Target(user.id());
		apply(target, request);
		return toResponse(targets.save(target));
	}

	public TargetResponse update(CurrentUser user, Long targetId, TargetRequest request) {
		Target target = requireAccessible(user, targetId);
		apply(target, request);
		return toResponse(targets.save(target));
	}

	public void delete(CurrentUser user, Long targetId) {
		Target target = requireAccessible(user, targetId);
		events.publishEvent(new TargetDeletedEvent(target.getId()));
		targets.delete(target);
	}

	private void apply(Target target, TargetRequest r) {
		target.setName(r.name().strip());
		target.setBaseUrl(stripTrailingSlash(r.baseUrl().strip()));
		target.setDescription(blankToNull(r.description()));
		target.setAuthorizationConfirmed(r.authorizationConfirmed());
		target.setLoginPath(blankToNull(r.loginPath()));
		target.setLoginUsernameField(blankToNull(r.loginUsernameField()));
		target.setLoginPasswordField(blankToNull(r.loginPasswordField()));
		target.setTokenJsonPath(blankToNull(r.tokenJsonPath()));
		target.setIdentityPath(blankToNull(r.identityPath()));
		target.setIdentityIdField(blankToNull(r.identityIdField()));
		target.setResetPath(blankToNull(r.resetPath()));
		target.setGroundTruthPath(blankToNull(r.groundTruthPath()));
		target.setOwnershipMetadataPath(blankToNull(r.ownershipMetadataPath()));
		target.setScenarioPath(blankToNull(r.scenarioPath()));
		if (r.controlAccountId() != null) {
			if (target.getId() == null) {
				throw ApiException.badRequest("Add the control account after creating the target");
			}
			accounts.findByIdAndTargetId(r.controlAccountId(), target.getId())
					.filter(a -> a.getRole() == AccountRole.CONTROL)
					.orElseThrow(() -> ApiException.badRequest("controlAccountId must be a CONTROL account of this target"));
		}
		target.setControlAccountId(r.controlAccountId());
	}

	private TargetResponse toResponse(Target t) {
		return TargetResponse.from(t, endpoints.countByTargetId(t.getId()), accounts.countByTargetId(t.getId()));
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

	private static String stripTrailingSlash(String url) {
		return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
	}
}
