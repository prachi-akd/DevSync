package com.secureapi.scanner.engine;

import com.secureapi.scanner.account.AccountAuthenticationException;
import com.secureapi.scanner.account.TargetAccount;
import com.secureapi.scanner.account.TargetAccountRepository;
import com.secureapi.scanner.account.TargetSessionFactory;
import com.secureapi.scanner.http.HttpExchange;
import com.secureapi.scanner.http.HttpExecutor;
import com.secureapi.scanner.scan.ScanOptions;
import com.secureapi.scanner.target.Target;
import java.util.List;
import org.springframework.stereotype.Component;

/** Switches a lab target to another authorization scenario using its control account. */
@Component
public class ScenarioSwitcher {

	private final TargetAccountRepository accounts;
	private final TargetSessionFactory sessionFactory;
	private final HttpExecutor http;
	private final LabClient lab;

	public ScenarioSwitcher(TargetAccountRepository accounts, TargetSessionFactory sessionFactory, HttpExecutor http,
			LabClient lab) {
		this.accounts = accounts;
		this.sessionFactory = sessionFactory;
		this.http = http;
		this.lab = lab;
	}

	public void apply(Target target, String payload) {
		if (target.getScenarioPath() == null || target.getControlAccountId() == null) {
			throw new ScanSetupException("Target has no scenario endpoint or control account");
		}
		TargetAccount control = accounts.findByIdAndTargetId(target.getControlAccountId(), target.getId())
				.orElseThrow(() -> new ScanSetupException("Control account not found"));
		ScanContext ctx = new ScanContext(target, List.of(), ScanOptions.defaults(), new RequestLedger(Integer.MAX_VALUE),
				http);
		try {
			ctx.setControlSession(sessionFactory.open(target, control, r -> ctx.send(r, RequestPurpose.CONTROL)));
		}
		catch (AccountAuthenticationException ex) {
			throw new ScanSetupException("Control account could not authenticate: " + ex.getMessage());
		}
		HttpExchange result = lab.applyScenario(ctx, payload);
		if (!result.isSuccess()) {
			throw new ScanSetupException("Target rejected the scenario (HTTP " + result.status() + ")");
		}
	}
}
