package com.secureapi.scanner.spec;

import com.secureapi.scanner.auth.CurrentUser;
import com.secureapi.scanner.common.ApiException;
import com.secureapi.scanner.spec.dto.EndpointResponse;
import com.secureapi.scanner.spec.dto.EndpointUpdateRequest;
import com.secureapi.scanner.spec.dto.SpecContentRequest;
import com.secureapi.scanner.spec.dto.SpecFetchRequest;
import com.secureapi.scanner.spec.dto.SpecSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/targets/{targetId}")
@Tag(name = "Specification", description = "OpenAPI import and endpoint discovery")
public class SpecController {

	private final SpecImportService service;

	public SpecController(SpecImportService service) {
		this.service = service;
	}

	@PostMapping("/spec")
	@Operation(summary = "Import an OpenAPI/Swagger document (JSON or YAML) supplied as text")
	public SpecSummaryResponse importContent(CurrentUser user, @PathVariable Long targetId,
			@Valid @RequestBody SpecContentRequest request) {
		return service.importContent(user, targetId, request.content(), request.sourceName());
	}

	@PostMapping(path = "/spec/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@Operation(summary = "Import an OpenAPI/Swagger file")
	public SpecSummaryResponse upload(CurrentUser user, @PathVariable Long targetId,
			@RequestPart("file") MultipartFile file) {
		try {
			return service.importContent(user, targetId, new String(file.getBytes(), StandardCharsets.UTF_8),
					file.getOriginalFilename());
		}
		catch (IOException ex) {
			throw ApiException.badRequest("Could not read the uploaded file");
		}
	}

	@PostMapping("/spec/fetch")
	@Operation(summary = "Fetch and import a specification from a URL")
	public SpecSummaryResponse fetch(CurrentUser user, @PathVariable Long targetId,
			@Valid @RequestBody SpecFetchRequest request) {
		return service.importFromUrl(user, targetId, request.url());
	}

	@GetMapping("/spec")
	@Operation(summary = "Summary of the latest imported specification")
	public SpecSummaryResponse latest(CurrentUser user, @PathVariable Long targetId) {
		return service.latest(user, targetId);
	}

	@GetMapping(path = "/spec/raw", produces = MediaType.TEXT_PLAIN_VALUE)
	@Operation(summary = "Raw content of the latest imported specification")
	public String raw(CurrentUser user, @PathVariable Long targetId) {
		return service.latestRaw(user, targetId);
	}

	@GetMapping("/endpoints")
	@Operation(summary = "Discovered endpoints with identifier and ownership analysis")
	public List<EndpointResponse> endpoints(CurrentUser user, @PathVariable Long targetId) {
		return service.listEndpoints(user, targetId);
	}

	@PatchMapping("/endpoints/{endpointId}")
	@Operation(summary = "Include or exclude an endpoint from scans")
	public EndpointResponse update(CurrentUser user, @PathVariable Long targetId, @PathVariable Long endpointId,
			@Valid @RequestBody EndpointUpdateRequest request) {
		return service.setExcluded(user, targetId, endpointId, request.excluded());
	}
}
