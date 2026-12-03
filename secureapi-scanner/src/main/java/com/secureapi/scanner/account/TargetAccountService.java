package com.secureapi.scanner.account;

import com.secureapi.scanner.account.dto.AccountRequest;
import com.secureapi.scanner.account.dto.AccountResponse;
import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.crypto.SecretCipher;
import com.secureapi.scanner.target.Target;
import com.secureapi.scanner.target.TargetDeletedEvent;
import com.secureapi.scanner.target.TargetRepository;
import com.secureapi.scanner.target.TargetService;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TargetAccountService {

	private final TargetAccountRepository accounts;
	private final TargetService targets;
	private final TargetRepository targetRepository;
	private final SecretCipher cipher;
	private final TargetSessionFactory sessions;
	private final ApplicationEventPublisher events;

	public TargetAccountService(TargetAccountRepository accounts, TargetService targets,
			TargetRepository targetRepository, SecretCipher cipher, TargetSessionFactory sessions,
			ApplicationEventPublisher events) {
		this.accounts = accounts;
		this.targets = targets;
		this.targetRepository = targetRepository;
		this.cipher = cipher;
		this.sessions = sessions;
		this.events = events;
	}

	@Transactional(readOnly = true)
	public List<AccountResponse> list(CurrentUser user, Long targetId) {
		targets.requireAccessible(user, targetId);
		return accounts.findAllByTargetIdOrderByIdAsc(targetId).stream().map(AccountResponse::from).toList();
	}

	public AccountResponse create(CurrentUser user, Long targetId, AccountRequest request) {
		targets.requireAccessible(user, targetId);
		if (accounts.existsByTargetIdAndLabel(targetId, request.label().strip())) {
			throw ApiException.conflict("An account with this label already exists for the target");
		}
		TargetAccount account = new TargetAccount(targetId);
		apply(account, request, true);
		return AccountResponse.from(accounts.save(account));
	}

	public AccountResponse update(CurrentUser user, Long targetId, Long accountId, AccountRequest request) {
		TargetAccount account = require(user, targetId, accountId);
		if (!account.getLabel().equals(request.label().strip())
				&& accounts.existsByTargetIdAndLabel(targetId, request.label().strip())) {
			throw ApiException.conflict("An account with this label already exists for the target");
		}
		apply(account, request, false);
		return AccountResponse.from(accounts.save(account));
	}

	public void delete(CurrentUser user, Long targetId, Long accountId) {
		TargetAccount account = require(user, targetId, accountId);
		Target target = targets.requireAccessible(user, targetId);
		if (account.getId().equals(target.getControlAccountId())) {
			target.setControlAccountId(null);
			targetRepository.save(target);
		}
		events.publishEvent(new AccountDeletedEvent(targetId, accountId));
		accounts.delete(account);
	}

	/** Logs in and resolves the identity, so configuration problems surface before a scan starts. */
	public AccountResponse verify(CurrentUser user, Long targetId, Long accountId) {
		Target target = targets.requireAccessible(user, targetId);
		TargetAccount account = require(user, targetId, accountId);
		try {
			AccountSession session = sessions.open(target, account);
			account.recordVerification(session.identity(), null);
		}
		catch (AccountAuthenticationException ex) {
			account.recordVerification(null, ex.getMessage());
		}
		return AccountResponse.from(accounts.save(account));
	}

	@EventListener
	void onTargetDeleted(TargetDeletedEvent event) {
		accounts.deleteAllByTargetId(event.targetId());
	}

	private TargetAccount require(CurrentUser user, Long targetId, Long accountId) {
		targets.requireAccessible(user, targetId);
		return accounts.findByIdAndTargetId(accountId, targetId)
				.orElseThrow(() -> ApiException.notFound("Account not found"));
	}

	private void apply(TargetAccount account, AccountRequest r, boolean creating) {
		account.setLabel(r.label().strip());
		account.setRole(r.role());
		account.setAuthType(r.authType());
		account.setUsername(r.username() == null || r.username().isBlank() ? null : r.username().strip());
		if (r.password() != null && !r.password().isEmpty()) {
			account.setPasswordEncrypted(cipher.encrypt(r.password()));
		}
		if (r.token() != null && !r.token().isBlank()) {
			account.setTokenEncrypted(cipher.encrypt(r.token().strip()));
		}
		switch (r.authType()) {
			case CREDENTIALS -> {
				if (account.getUsername() == null || account.getPasswordEncrypted() == null) {
					throw ApiException.badRequest("CREDENTIALS accounts need a username and password");
				}
				account.setTokenEncrypted(null);
			}
			case STATIC_TOKEN -> {
				if (account.getTokenEncrypted() == null) {
					throw ApiException.badRequest("STATIC_TOKEN accounts need a token");
				}
				if (creating) {
					account.setPasswordEncrypted(null);
				}
			}
		}
	}
}
