package com.secureapi.scanner.discovery;

import com.secureapi.scanner.account.AccountSession;
import com.secureapi.scanner.config.ScannerProperties;
import com.secureapi.scanner.engine.RequestPurpose;
import com.secureapi.scanner.engine.ScanContext;
import com.secureapi.scanner.engine.analysis.ResponseAnalyzer;
import com.secureapi.scanner.engine.analysis.ResponseClass;
import com.secureapi.scanner.http.HttpExchange;
import com.secureapi.scanner.http.TestRequest;
import com.secureapi.scanner.spec.ApiEndpoint;
import com.secureapi.scanner.spec.EndpointAction;
import com.secureapi.scanner.spec.OwnershipHintSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Lists every collection as every test account and records what each account can see. Both
 * approaches consume these observations; only the ownership-aware approach reasons about owners.
 */
@Component
public class ResourceHarvester {

	private final ResponseAnalyzer analyzer;
	private final int maxObjectsPerAccount;

	public ResourceHarvester(ResponseAnalyzer analyzer, ScannerProperties properties) {
		this.analyzer = analyzer;
		this.maxObjectsPerAccount = properties.engine().maxObjectsPerAccount();
	}

	public Observations harvest(ScanContext ctx) {
		Observations observations = new Observations();
		Map<String, ResourceDescriptor> specDescriptors = specDescriptors(ctx.allEndpoints());

		for (ApiEndpoint list : ctx.allEndpoints()) {
			if (list.getAction() != EndpointAction.LIST || !list.isTestable() || list.isExcluded()) {
				continue;
			}
			String resource = list.getResourcePath();
			Map<Long, List<JsonNode>> raw = new HashMap<>();
			for (AccountSession session : ctx.testSessions()) {
				HttpExchange exchange = ctx.send(TestRequest.of("GET", ctx.url(list.getPath()), session.token(), null),
						RequestPurpose.DISCOVERY);
				if (analyzer.classify(exchange) != ResponseClass.SUCCESS) {
					continue;
				}
				List<JsonNode> objects = analyzer.extractObjects(analyzer.parse(exchange));
				raw.put(session.accountId(),
						objects.size() > maxObjectsPerAccount ? objects.subList(0, maxObjectsPerAccount) : objects);
			}
			List<JsonNode> all = raw.values().stream().flatMap(List::stream).toList();
			ResourceDescriptor detected = FieldDetector.detect(resource, all);
			ResourceDescriptor spec = specDescriptors.get(resource);
			ResourceDescriptor merged = spec == null ? detected
					: spec.withDetectedFields(detected.idField(), detected.uuidField(), detected.ownerField());
			observations.putDescriptor(merged);
			observations.putDetectedDescriptor(detected);
			raw.forEach((accountId, objects) -> {
				List<ObservedObject> observed = new ArrayList<>();
				objects.forEach(o -> observed.add(FieldDetector.read(merged, o)));
				observations.record(resource, accountId, observed);
			});
		}
		specDescriptors.forEach((resource, d) -> {
			if (observations.descriptor(resource).isEmpty()) {
				observations.putDescriptor(d);
			}
		});
		return observations;
	}

	private static Map<String, ResourceDescriptor> specDescriptors(List<ApiEndpoint> endpoints) {
		Map<String, ResourceDescriptor> result = new HashMap<>();
		for (ApiEndpoint e : endpoints) {
			if (e.getResourcePath() == null) {
				continue;
			}
			ResourceDescriptor candidate = new ResourceDescriptor(e.getResourcePath(), e.getIdField(), e.getUuidField(),
					e.getOwnerField(), e.getHintSource());
			result.merge(e.getResourcePath(), candidate,
					(a, b) -> a.hintSource() == OwnershipHintSource.NONE ? b : a);
		}
		return result;
	}
}
