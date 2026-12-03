package com.secureapi.scanner.target.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TargetRequest(
		@NotBlank @Size(max = 120) String name,
		@NotBlank @Size(max = 500) @Pattern(regexp = "https?://[^\\s]+", message = "must be an http(s) URL") String baseUrl,
		@Size(max = 1000) String description,
		@AssertTrue(message = "you must confirm you are authorized to test this API") boolean authorizationConfirmed,
		@Size(max = 300) @Pattern(regexp = "^$|/.*", message = "must start with /") String loginPath,
		@Size(max = 80) String loginUsernameField,
		@Size(max = 80) String loginPasswordField,
		@Size(max = 120) String tokenJsonPath,
		@Size(max = 300) @Pattern(regexp = "^$|/.*", message = "must start with /") String identityPath,
		@Size(max = 80) String identityIdField,
		@Size(max = 300) @Pattern(regexp = "^$|/.*", message = "must start with /") String resetPath,
		@Size(max = 300) @Pattern(regexp = "^$|/.*", message = "must start with /") String groundTruthPath,
		@Size(max = 300) @Pattern(regexp = "^$|/.*", message = "must start with /") String ownershipMetadataPath,
		@Size(max = 300) @Pattern(regexp = "^$|/.*", message = "must start with /") String scenarioPath,
		Long controlAccountId) {
}
