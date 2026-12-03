package com.secureapi.scanner.ownership.declaration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record DeclarationRequest(
		@NotBlank @Size(max = 500) @Pattern(regexp = "/.*", message = "must start with /") String resourcePath,
		@NotBlank @Size(max = 120) String objectId,
		Long ownerAccountId,
		@Valid @Size(max = 50) List<GrantDeclaration> grants,
		@Size(max = 500) String note) {
}
