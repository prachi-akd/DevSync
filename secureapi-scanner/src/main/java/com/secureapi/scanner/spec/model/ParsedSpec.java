package com.secureapi.scanner.spec.model;

import com.secureapi.scanner.spec.SpecFormat;
import java.util.List;

public record ParsedSpec(SpecFormat format, String title, String version, String serverUrl,
		List<DiscoveredEndpoint> endpoints, List<String> warnings) {
}
