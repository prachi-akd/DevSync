package com.secureapi.scanner.ownership.declaration;

import com.secureapi.scanner.account.AccountDeletedEvent;
import com.secureapi.scanner.account.TargetAccountRepository;
import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.target.TargetDeletedEvent;
import com.secureapi.scanner.target.TargetService;
import java.util.List;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DeclarationService {

	private final OwnershipDeclarationRepository declarations;
	private final TargetAccountRepository accounts;
	private final TargetService targets;

	public DeclarationService(OwnershipDeclarationRepository declarations, TargetAccountRepository accounts,
			TargetService targets) {
		this.declarations = declarations;
		this.accounts = accounts;
		this.targets = targets;
	}

	@Transactional(readOnly = true)
	public List<DeclarationResponse> list(CurrentUser user, Long targetId) {
		targets.requireAccessible(user, targetId);
		return declarations.findAllByTargetIdOrderByResourcePathAscObjectIdAsc(targetId).stream()
				.map(DeclarationResponse::from).toList();
	}

	public DeclarationResponse create(CurrentUser user, Long targetId, DeclarationRequest request) {
		targets.requireAccessible(user, targetId);
		if (declarations.existsByTargetIdAndResourcePathAndObjectId(targetId, request.resourcePath(),
				request.objectId().strip())) {
			throw ApiException.conflict("This object already has a declaration; edit it instead");
		}
		OwnershipDeclaration declaration = new OwnershipDeclaration(targetId);
		apply(targetId, declaration, request);
		return DeclarationResponse.from(declarations.save(declaration));
	}

	public DeclarationResponse update(CurrentUser user, Long targetId, Long id, DeclarationRequest request) {
		targets.requireAccessible(user, targetId);
		OwnershipDeclaration declaration = declarations.findByIdAndTargetId(id, targetId)
				.orElseThrow(() -> ApiException.notFound("Declaration not found"));
		apply(targetId, declaration, request);
		return DeclarationResponse.from(declarations.save(declaration));
	}

	public void delete(CurrentUser user, Long targetId, Long id) {
		targets.requireAccessible(user, targetId);
		declarations.delete(declarations.findByIdAndTargetId(id, targetId)
				.orElseThrow(() -> ApiException.notFound("Declaration not found")));
	}

	@EventListener
	void onTargetDeleted(TargetDeletedEvent event) {
		declarations.deleteAllByTargetId(event.targetId());
	}

	@EventListener
	void onAccountDeleted(AccountDeletedEvent event) {
		for (OwnershipDeclaration d : declarations.findAllByTargetIdOrderByResourcePathAscObjectIdAsc(event.targetId())) {
			boolean changed = false;
			if (event.accountId().equals(d.getOwnerAccountId())) {
				d.setOwnerAccountId(null);
				changed = true;
			}
			if (d.getGrants().stream().anyMatch(g -> g.accountId().equals(event.accountId()))) {
				d.setGrants(d.getGrants().stream().filter(g -> !g.accountId().equals(event.accountId())).toList());
				changed = true;
			}
			if (changed) {
				declarations.save(d);
			}
		}
	}

	private void apply(Long targetId, OwnershipDeclaration d, DeclarationRequest r) {
		if (r.ownerAccountId() != null) {
			requireAccount(targetId, r.ownerAccountId());
		}
		List<GrantDeclaration> grants = r.grants() == null ? List.of() : r.grants();
		grants.forEach(g -> requireAccount(targetId, g.accountId()));
		d.setResourcePath(r.resourcePath().strip());
		d.setObjectId(r.objectId().strip());
		d.setOwnerAccountId(r.ownerAccountId());
		d.setGrants(grants);
		d.setNote(r.note());
	}

	private void requireAccount(Long targetId, Long accountId) {
		accounts.findByIdAndTargetId(accountId, targetId)
				.orElseThrow(() -> ApiException.badRequest("Account " + accountId + " does not belong to this target"));
	}
}
