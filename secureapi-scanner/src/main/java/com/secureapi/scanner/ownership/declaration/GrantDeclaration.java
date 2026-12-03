package com.secureapi.scanner.ownership.declaration;

import com.secureapi.scanner.ownership.AccessPermission;
import jakarta.validation.constraints.NotNull;

public record GrantDeclaration(@NotNull Long accountId, @NotNull AccessPermission permission) {
}
